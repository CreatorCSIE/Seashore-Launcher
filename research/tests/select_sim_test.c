// Bug2 拾取仿真离线单测：复刻 gl4es select 几何验收（近裁剪+三维 Liang-Barsky+屏含测试）
// 编译: gcc select_sim_test.c -o select_sim_test -lm && ./select_sim_test
#include <stdio.h>
#include <string.h>
#include <math.h>

typedef float GLfloat;
typedef int GLboolean;
#define GLboolean_ok 1

// ---- gl4es 约定：列主存 b[col*4+row]，vector_matrix 计算 c = M·a ----
void vector_matrix(const float *a, const float *b, float *c) {
    const float a0=a[0], a1=a[1], a2=a[2], a3=a[3];
    c[0] = a0*b[0] + a1*b[4] + a2*b[8]  + a3*b[12];
    c[1] = a0*b[1] + a1*b[5] + a2*b[9]  + a3*b[13];
    c[2] = a0*b[2] + a1*b[6] + a2*b[10] + a3*b[14];
    c[3] = a0*b[3] + a1*b[7] + a2*b[11] + a3*b[15];
}
// c = a · b（标准矩阵乘，列主存）
void matrix_mul(const float *a, const float *b, float *c) {
    float t[16];
    for (int col=0; col<4; col++)
        for (int row=0; row<4; row++)
            t[col*4+row] = a[row]*b[col*4+0] + a[4+row]*b[col*4+1] + a[8+row]*b[col*4+2] + a[12+row]*b[col*4+3];
    memcpy(c, t, sizeof(t));
}

// ---- 从 render.c 逐字复刻的三个验收函数 + select_transform ----
void select_transform(GLfloat *a, const GLfloat *mvp) { vector_matrix(a, mvp, a); }

GLboolean select_point_in_viewscreen(const GLfloat *a) {
    if (a[3]<=0.0f) return 0;
    GLfloat x = a[0]/a[3], y = a[1]/a[3], z = a[2]/a[3];
    if (x>-1.0 && x<1.0 && y>-1.0 && y<1.0 && z>-1.0 && z<1.0) return 1;
    return 0;
}

GLboolean select_segment_in_viewscreen(const GLfloat *a, const GLfloat *b) {
    const GLfloat EPS = 1e-4f;
    GLfloat pa[4], pb[4];
    memcpy(pa, a, sizeof(pa));
    memcpy(pb, b, sizeof(pb));
    if (pa[3] <= EPS && pb[3] <= EPS) return 0;
    if (pa[3] <= EPS || pb[3] <= EPS) {
        int ia = (pa[3] <= EPS);
        GLfloat *p = ia ? pa : pb;
        const GLfloat *q = ia ? pb : pa;
        GLfloat t = (EPS - p[3]) / (q[3] - p[3]);
        for (int k = 0; k < 4; k++) p[k] += (q[k] - p[k]) * t;
    }
    GLfloat na[4] = {pa[0]/pa[3], pa[1]/pa[3], pa[2]/pa[3], 1.0f};
    GLfloat nb[4] = {pb[0]/pb[3], pb[1]/pb[3], pb[2]/pb[3], 1.0f};
    if (select_point_in_viewscreen(na)) return 1;
    if (select_point_in_viewscreen(nb)) return 1;
    GLfloat v[3] = {nb[0]-na[0], nb[1]-na[1], nb[2]-na[2]};
    GLfloat p[6] = {-v[0], v[0], -v[1], v[1], -v[2], v[2]};
    GLfloat q[6] = {na[0] + 1.0f, 1.0f - na[0], na[1] + 1.0f, 1.0f - na[1], na[2] + 1.0f, 1.0f - na[2]};
    GLfloat u1 = 0.0f, u2 = 1.0f;
    for (int i=0; i<6; i++) {
        if (p[i] == 0.0f) { if (q[i]<0.0f) return 0; }
        else {
            GLfloat t = q[i]/p[i];
            if (p[i]<0.0) { if(t>u2) return 0; else if(u1<t) u1=t; }
            else if (p[i]>0.0) { if(t<u1) return 0; else if (u2>t) u2=t; }
        }
    }
    return 1;
}

GLboolean select_triangle_in_viewscreen(const GLfloat *a, const GLfloat *b, const GLfloat *c) {
    const GLfloat EPS = 1e-4f;
    const GLfloat *v[3] = {a, b, c};
    GLfloat out[4][4];
    int n = 0;
    for (int i = 0; i < 3; i++) {
        const GLfloat *cur = v[i];
        const GLfloat *nxt = v[(i + 1) % 3];
        int cin = (cur[3] > EPS), nin = (nxt[3] > EPS);
        if (cin && n < 4) { memcpy(out[n], cur, sizeof(GLfloat) * 4); n++; }
        if (cin != nin && n < 4) {
            GLfloat t = (EPS - cur[3]) / (nxt[3] - cur[3]);
            for (int k = 0; k < 4; k++) out[n][k] = cur[k] + (nxt[k] - cur[k]) * t;
            n++;
        }
    }
    if (n < 3) return 0;
    for (int i = 0; i < n; i++) {
        out[i][0] /= out[i][3]; out[i][1] /= out[i][3]; out[i][2] /= out[i][3]; out[i][3] = 1.0f;
    }
    for (int i = 0; i < n; i++)
        if (select_segment_in_viewscreen(out[i], out[(i + 1) % n])) return 1;
    GLfloat zlo = out[0][2], zhi = out[0][2];
    for (int i = 1; i < n; i++) {
        if (out[i][2] < zlo) zlo = out[i][2];
        if (out[i][2] > zhi) zhi = out[i][2];
    }
    if (zhi < -1.0f || zlo > 1.0f) return 0;
    #define sgn(p1, p2, p3) (p1[0]-p3[0])*(p2[1]-p3[1])-(p2[0]-p3[0])*(p1[1]-p3[1])
    for (int t = 0; t < n - 2; t++) {
        const GLfloat *t0 = out[0], *t1 = out[t+1], *t2 = out[t+2];
        for (int i=0; i<4; i++) {
            GLboolean b1,b2,b3;
            GLfloat pt[4];
            pt[0] = (i%2)?+1.0f:-1.0f;
            pt[1] = (i/2)?+1.0f:-1.0f;
            pt[2] = 0.0f; pt[3] = 1.0f;
            b1 = (sgn(pt, t0, t1))<0.0f;
            b2 = (sgn(pt, t1, t2))<0.0f;
            b3 = (sgn(pt, t2, t0))<0.0f;
            if ((b1==b2) && (b2==b3)) return 1;
        }
    }
    #undef sgn
    return 0;
}

// ---- 场景构造：c0.0.13a 视口 2712x1220, pick 区 5x5 中心 (1356,610), gluPerspective(70, aspect, 0.05, 100) ----
static void load_identity(float *m){ memset(m,0,16*4); m[0]=m[5]=m[10]=m[15]=1; }
static void mult_translate(float *m, float x, float y, float z){ float t[16]; load_identity(t); t[12]=x;t[13]=y;t[14]=z; matrix_mul(m,t,m); }
static void mult_rotX(float *m, float deg){ float r=deg*M_PI/180, c=cosf(r), s=sinf(r), t[16]; load_identity(t);
    t[5]=c;t[6]=s;t[9]=-s;t[10]=c; matrix_mul(m,t,m); }
static void mult_rotY(float *m, float deg){ float r=deg*M_PI/180, c=cosf(r), s=sinf(r), t[16]; load_identity(t);
    t[0]=c;t[2]=-s;t[8]=s;t[10]=c; matrix_mul(m,t,m); }

static void glu_pick_matrix(float *m, float cx, float cy, float w, float h, float vx, float vy, float vw, float vh) {
    memset(m,0,16*4);
    if (w==0||h==0) return;
    m[0] = 2.0f*vw/w; m[5] = 2.0f*vh/h; m[10]=1; m[15]=1;
    m[12] = (vw/2.0f + vx - cx) * (2.0f/w);
    m[13] = (vh/2.0f + vy - cy) * (2.0f/h);
}
static void glu_perspective(float *m, float fovy, float aspect, float zn, float zf) {
    float f = 1.0f/tanf(fovy*M_PI/360.0f);
    memset(m,0,16*4);
    m[0]=f/aspect; m[5]=f; m[10]=(zf+zn)/(zn-zf); m[11]=-1; m[14]=2*zf*zn/(zn-zf);
}

static int fails = 0;
static void expect(const char *name, GLboolean got, GLboolean want) {
    printf("%-46s got=%d want=%d %s\n", name, got, want, got==want?"OK":"<<<< FAIL");
    if (got!=want) fails++;
}

int main(void) {
    const float VW=2712, VH=1220;
    float pick[16], persp[16], proj[16], mv[16], mvp[16];
    glu_pick_matrix(pick, 1356, 610, 5, 5, 0, 0, VW, VH);
    glu_perspective(persp, 70.0f, VW/VH, 0.05f, 100.0f);
    matrix_mul(persp, pick, proj);

    // 玩家眼 (97.5, 34.0, 138.5)，看向方块 -z 面中心 (97.5, 32.5, 136)：俯角 atan2(1.5,2.5)=30.96°
    load_identity(mv);
    mult_rotX(mv, +30.964f);   // 注意 GL 约定先转后移：MV = Rx * T(-eye)
    mult_translate(mv, -97.5f, -34.0f, -138.5f);
    matrix_mul(proj, mv, mvp);

    // 方块 (97,32,135) 的 -z 面（面向玩家）：4 角，两个三角形
    GLfloat q[4][4] = {
        {97,32,136,1},{98,32,136,1},{98,33,136,1},{97,33,136,1}
    };
    for (int i=0;i<4;i++) select_transform(q[i], mvp);
    printf("face corner clip:\n");
    for (int i=0;i<4;i++) printf("  v%d=[%.1f,%.1f,%.1f, w=%.2f] ndc=(%.2f,%.2f,%.3f)\n",
        i, q[i][0],q[i][1],q[i][2],q[i][3], q[i][0]/q[i][3], q[i][1]/q[i][3], q[i][2]/q[i][3]);
    expect("准星下块 -z 面 三角A", select_triangle_in_viewscreen(q[0],q[1],q[2]), 1);
    expect("准星下块 -z 面 三角B", select_triangle_in_viewscreen(q[0],q[2],q[3]), 1);

    // 旁边一格 (99,32,135) 的 -z 面：应不在 5px 拾取窗内（pick 放大后仍出框）
    GLfloat s[4][4] = {
        {99,32,136,1},{100,32,136,1},{100,33,136,1},{99,33,136,1}
    };
    for (int i=0;i<4;i++) select_transform(s[i], mvp);
    printf("side corner ndc=(%.1f,%.1f)\n", s[0][0]/s[0][3], s[0][1]/s[0][3]);
    expect("侧向 2 格块 -z 面（应拒）", select_triangle_in_viewscreen(s[0],s[1],s[2]), 0);

    // 身后块（w<0）：应拒
    GLfloat r[4][4] = {
        {97,32,140,1},{98,32,140,1},{98,33,140,1},{97,33,140,1}
    };
    for (int i=0;i<4;i++) select_transform(r[i], mvp);
    printf("behind corner w=%.2f\n", r[0][3]);
    expect("身后块 -z 面（应拒）", select_triangle_in_viewscreen(r[0],r[1],r[2]), 0);

    // 跨近平面的大三角：应裁后保留可见部分继续测（这里给一个覆盖准星的近大面）
    // 直接用例：视线正中远处的大墙（z=100 平面，y 跨视线，全部在相机前）应命中
    GLfloat big[4][4] = {
        {-50,10,100,1},{250,10,100,1},{250,60,100,1},{-50,60,100,1}
    };
    for (int i=0;i<4;i++) select_transform(big[i], mvp);
    expect("远处大墙 三角A（应命中）", select_triangle_in_viewscreen(big[0],big[1],big[2]), 1);

    // 纯 z 带外：面在 far 之外 (z=200 格) 且盖屏 —— 真 GL 应裁掉 → 拒
    GLfloat far1[4][4] = {
        {-500,32,-200,1},{500,32,-200,1},{500,300,-200,1},{-500,300,-200,1}
    };
    // 相机在 z=138.5 看向 -z，目标 z=-200 距离 338 > far=100 → z_ndc>1
    for (int i=0;i<4;i++) select_transform(far1[i], mvp);
    printf("far plane ndc z=%.2f\n", far1[0][2]/far1[0][3]);
    expect("超出远平面大面（应拒）", select_triangle_in_viewscreen(far1[0],far1[1],far1[2]), 0);

    printf("\n%s\n", fails? "存在 FAIL" : "全部通过");
    return fails;
}
