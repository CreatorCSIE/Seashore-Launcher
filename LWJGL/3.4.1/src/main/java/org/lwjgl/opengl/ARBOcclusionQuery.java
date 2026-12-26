package org.lwjgl.opengl;

import java.nio.IntBuffer;

/**
 * ★Seashore：ARBOcclusionQuery 覆写类（Bug4：Zink/Mesa 下 inf-20100618 遮挡剔除 NoSuchMethodError）。
 *
 * 上游 LWJGL3 的 ARBOcclusionQuery 只提供 glGetQueryObjectuivARB（多一个 i），
 * 而 LWJGL2 时代游戏（inf-20100618 RenderGlobal）调用 LWJGL2 旧名
 * glGetQueryObjectuARB(int,int,IntBuffer) → 运行时 NoSuchMethodError。
 * gl4es 不上报 GL_ARB_occlusion_query，游戏走不到该路径；Zink/Mesa 如实上报才暴露。
 *
 * 本类经 LWJGL/<ver>/src 覆写层进入 merged-modules jar（本仓编译类优先于官方 lwjgl-opengl.jar），
 * 保留 LWJGL3 原有 API 全部签名（转发到官方 GL15），并补 LWJGL2 兼容别名。
 */
public class ARBOcclusionQuery {
    public static final int GL_SAMPLES_PASSED_ARB = 0x8914;
    public static final int GL_QUERY_COUNTER_BITS_ARB = 0x8864;
    public static final int GL_CURRENT_QUERY_ARB = 0x8865;
    public static final int GL_QUERY_RESULT_ARB = 0x8866;
    public static final int GL_QUERY_RESULT_AVAILABLE_ARB = 0x8867;

    protected ARBOcclusionQuery() {
        throw new UnsupportedOperationException();
    }

    public static void glGenQueriesARB(IntBuffer ids) {
        GL15.glGenQueries(ids);
    }

    public static int glGenQueriesARB() {
        return GL15.glGenQueries();
    }

    public static void glGenQueriesARB(int[] ids) {
        GL15.glGenQueries(ids);
    }

    public static void glDeleteQueriesARB(IntBuffer ids) {
        GL15.glDeleteQueries(ids);
    }

    public static void glDeleteQueriesARB(int id) {
        GL15.glDeleteQueries(id);
    }

    public static void glDeleteQueriesARB(int[] ids) {
        GL15.glDeleteQueries(ids);
    }

    public static boolean glIsQueryARB(int id) {
        return GL15.glIsQuery(id);
    }

    public static void glBeginQueryARB(int target, int id) {
        GL15.glBeginQuery(target, id);
    }

    public static void glEndQueryARB(int target) {
        GL15.glEndQuery(target);
    }

    public static void glGetQueryivARB(int target, int pname, IntBuffer params) {
        GL15.glGetQueryiv(target, pname, params);
    }

    public static void glGetQueryivARB(int target, int pname, int[] params) {
        GL15.glGetQueryiv(target, pname, params);
    }

    public static int glGetQueryiARB(int target, int pname) {
        return GL15.glGetQueryi(target, pname);
    }

    public static void glGetQueryObjectivARB(int id, int pname, IntBuffer params) {
        GL15.glGetQueryObjectiv(id, pname, params);
    }

    public static void glGetQueryObjectivARB(int id, int pname, long params) {
        GL15.glGetQueryObjectiv(id, pname, params);
    }

    public static void glGetQueryObjectivARB(int id, int pname, int[] params) {
        GL15.glGetQueryObjectiv(id, pname, params);
    }

    public static int glGetQueryObjectiARB(int id, int pname) {
        return GL15.glGetQueryObjecti(id, pname);
    }

    public static void glGetQueryObjectuivARB(int id, int pname, IntBuffer params) {
        GL15.glGetQueryObjectuiv(id, pname, params);
    }

    public static void glGetQueryObjectuivARB(int id, int pname, long params) {
        GL15.glGetQueryObjectuiv(id, pname, params);
    }

    public static void glGetQueryObjectuivARB(int id, int pname, int[] params) {
        GL15.glGetQueryObjectuiv(id, pname, params);
    }

    public static int glGetQueryObjectuiARB(int id, int pname) {
        return GL15.glGetQueryObjectui(id, pname);
    }

    // ★Seashore：LWJGL2 兼容别名（LWJGL3 更名为 glGetQueryObjectuivARB，旧名缺失即崩溃点）
    public static void glGetQueryObjectuARB(int id, int pname, IntBuffer params) {
        GL15.glGetQueryObjectuiv(id, pname, params);
    }

    public static void glGetQueryObjectuARB(int id, int pname, int[] params) {
        GL15.glGetQueryObjectuiv(id, pname, params);
    }
}
