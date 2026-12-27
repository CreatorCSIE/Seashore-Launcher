package sun.awt.peer.cacio;

import java.awt.Component;
import java.awt.Dialog;
import java.awt.FileDialog;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.lang.reflect.Field;
import java.util.LinkedHashSet;
import java.util.Properties;
import javax.swing.filechooser.FileFilter;

/**
 * ★ Seashore 批 D 修补版（覆盖 cacio-shared-1.10 里的同名类，走 -Xbootclasspath/p 通道）。
 *
 * <p>病根（案卷 zl2-rebase-delta.md §8.9）：cacio 的 AWT 窗口在安卓上没有呈现路径
 * （{@code setZOrder: NOT YET IMPLEMENTED}），FileDialog 永远弹不出来；原版还在
 * postInitSwingComponent 里 {@code new File(null)} 直接 NPE。远古版（classic c0.30 的
 * .mine、indev/infdev 的 .mclevel）离线存读档全靠这个 FileDialog 拿「目录+文件名」，
 * 所以必须<b>替游戏作答</b>。
 *
 * <p>两条路（用户拍板都要通）：
 * <ol>
 *   <li><b>filemanager 挑选面（首选）</b>：peer 向启动器文件信箱
 *       （{@code -Dseashore.pickbox} 指定目录）写请求件 {@code req-<id>.properties}，
 *       游戏进程侧 watcher 协程发现后拉起 ZL2 filemanager 挑选模式（选目录+主名），
 *       回写响应件 {@code resp-<id>.properties}，peer 轮询收到后作答。
 *       无 ack（watcher 不在）/ 超时 → 回退自动作答，游戏不卡死（fail-open）；
 *       用户显式取消 → 尊重取消（file=null，游戏跳过存/读）。</li>
 *   <li><b>自动作答（回退）</b>：读=目录内匹配最新文件（含后缀全名）；
 *       存=目录内唯一同后缀存档沿用主名，否则自动起名（世界 / 世界2 …，只给主名，
 *       游戏自己补后缀）。</li>
 * </ol>
 *
 * <p>QCL 四教训（全部吸收）：
 * ① 保存沿用目录内唯一同 ext 存档，避免每存一次多一个文件；
 * ② 读取必须返回<b>含后缀全名</b>（游戏拼路径不补后缀），保存只给<b>主名</b>（游戏自己补后缀）；
 * ③ 收场时序 = super.setVisible(true) 让模态循环跑起来 → 另线程延迟反射改
 *    {@code java.awt.Component.visible}=false + {@code Dialog.hide()}，模态循环才会返回；
 * ④ 默认目录 = user.home（即 gameHome，启动器注入）下 saves/ mkdirs 兜底，再退 user.home。
 *
 * <p>在线存档路（classic LevelIO HTTP POST）正交：由 legacyfix-attic LevelProxyPatch
 * （-Dlf.proxy.levelServer=local）代理，不经 FileDialog，本类不掺和。
 */
class CacioFileDialogPeer extends CacioDialogPeer implements java.awt.peer.FileDialogPeer {
    /** watcher 缺席判定：请求写出后等多久没收到 ack。 */
    private static final long ACK_TIMEOUT_MS = 4000L;
    /** 玩家挑选上限：从 ack 起到响应件写出。 */
    private static final long RESP_TIMEOUT_MS = 180000L;
    private static final long POLL_MS = 300L;
    /** filter 不可探测时按候选后缀试探（classic / indev / infdev 已知面）。 */
    private static final String[] KNOWN_EXTS = {"mine", "mclevel", "map", "dat"};

    /* 保留原 jar 里的内部类，避免外部引用不到。 */
    public static class ProxyFilter extends FileFilter {
        private FilenameFilter target;

        ProxyFilter(FilenameFilter f) {
            this.target = f;
        }

        public boolean accept(File f) {
            return this.target.accept(f.getAbsoluteFile().getParentFile(), f.getName());
        }

        public String getDescription() {
            return "No description";
        }
    }

    public CacioFileDialogPeer(FileDialog d, PlatformWindowFactory pwf) {
        super(d, pwf);
        System.out.println("[Seashore-cacio] 补丁类被加载：构造 CacioFileDialogPeer");
    }

    @Override
    public void postInitSwingComponent() {
        super.postInitSwingComponent();
        // ★不再挂 JFileChooser 数据容器（v145 遗留死代码；且批 D Swing 线已把
        // javax.swing.JFileChooser 整体替身化，这里再引用会撞上非 Component 的同名类）。
        // 作答逻辑全部直接读写 FileDialog 本体，见 setVisible。
    }

    /**
     * 以下三件是 FileDialogPeer 接口件，游戏经 FileDialog.setDirectory/setFile/
     * setFilenameFilter 转发进来；值都存于 FileDialog 本体字段，setVisible 里直接
     * fd.getDirectory()/fd.getFile()/fd.getFilenameFilter() 读，故此处无需落存。
     * （原版在这里 new File(null) → NPE，判空防护由"不落存"天然达成。）
     */
    public void setFile(String file) {
    }

    public void setDirectory(String dir) {
    }

    public void setFilenameFilter(FilenameFilter filter) {
    }

    /**
     * ★ 核心：不显示界面（本来也显示不了），替游戏作答后收场。
     * 时序（教训③）：先写信箱请求 → super.setVisible(true) 让模态循环跑起来 →
     * 轮询线程拿到答案写进 fd → 反射改 visible=false + hide() 让模态循环返回。
     */
    @Override
    public void setVisible(boolean visible) {
        if (!visible) {
            super.setVisible(false);
            return;
        }
        final FileDialog fd = (FileDialog) getAWTComponent();
        final boolean saving = fd.getMode() == FileDialog.SAVE;
        final String dir = resolveDirectory(fd);
        final File dirFile = new File(dir);
        final FilenameFilter filter = safeFilter(fd);
        final String exts = probeExts(dirFile, filter);
        System.out.println("[Seashore-cacio] FileDialog " + (saving ? "保存" : "读取")
                + " dir=" + dir + " exts=" + exts);

        final long id = System.currentTimeMillis();
        boolean asked = false;
        File box = mailboxDir();
        if (box != null) {
            asked = writeRequest(box, id, saving, dir, exts, safeTitle(fd));
        }
        super.setVisible(true);
        if (asked) {
            new Thread(new Runnable() {
                public void run() {
                    handleMailbox(fd, box, id, saving, dirFile, filter, exts);
                }
            }, "seashore-cacio-pick").start();
        } else {
            // 无信箱通道（非启动器拉起 / 写失败）：直接自动作答
            applyFallback(fd, saving, dirFile, filter, exts);
            scheduleClose(700L);
        }
    }

    // ---------------- 信箱协议 ----------------

    private static File mailboxDir() {
        try {
            String box = System.getProperty("seashore.pickbox");
            if (box == null || box.isEmpty()) {
                return null;
            }
            File dir = new File(box);
            if (!dir.isDirectory() && !dir.mkdirs()) {
                return null;
            }
            return dir;
        } catch (Throwable t) {
            return null;
        }
    }

    private static File reqFile(File box, long id) {
        return new File(box, "req-" + id + ".properties");
    }

    private static File ackFile(File box, long id) {
        return new File(box, "ack-" + id + ".properties");
    }

    private static File respFile(File box, long id) {
        return new File(box, "resp-" + id + ".properties");
    }

    /** 请求件先写 .tmp 再改名，watcher 不会读到半截。 */
    private static boolean writeRequest(File box, long id, boolean saving,
                                        String dir, String exts, String title) {
        try {
            Properties p = new Properties();
            p.setProperty("mode", saving ? "save" : "load");
            p.setProperty("dir", dir);
            p.setProperty("exts", exts);
            p.setProperty("title", title);
            File tmp = new File(box, "req-" + id + ".properties.tmp");
            Writer w = new OutputStreamWriter(new FileOutputStream(tmp), "UTF-8");
            try {
                p.store(w, "seashore pick request");
            } finally {
                w.close();
            }
            File target = reqFile(box, id);
            if (!tmp.renameTo(target)) {
                tmp.delete();
                return target.exists();
            }
            System.out.println("[Seashore-cacio] 信箱请求已写出：" + target.getName());
            return true;
        } catch (Throwable t) {
            System.out.println("[Seashore-cacio] 信箱请求写出失败：" + t);
            return false;
        }
    }

    /** 轮询 ack → resp；缺席/超时回退自动作答；显式取消回 null 作答（游戏跳过）。 */
    private void handleMailbox(FileDialog fd, File box, long id, boolean saving,
                               File dirFile, FilenameFilter filter, String exts) {
        String outcome;
        Properties resp = null;
        try {
            if (!waitUntil(ackFile(box, id), ACK_TIMEOUT_MS)) {
                outcome = "watcher 缺席（无 ack），回退自动作答";
            } else {
                File respF = respFile(box, id);
                if (!waitUntil(respF, RESP_TIMEOUT_MS)) {
                    outcome = "等待挑选超时，回退自动作答";
                } else {
                    resp = loadProperties(respF);
                    if (resp == null) {
                        outcome = "响应件不可读，回退自动作答";
                    } else if ("1".equals(resp.getProperty("cancel"))) {
                        outcome = "玩家取消";
                    } else {
                        outcome = "玩家作答";
                    }
                }
            }
            if ("玩家作答".equals(outcome)) {
                applyPicked(fd, saving, resp);
            } else if ("玩家取消".equals(outcome)) {
                // 显式取消尊重玩家意图：file 清 null（游戏侧判 getFile()==null 即跳过存/读）
                applyCancel(fd);
            } else {
                applyFallback(fd, saving, dirFile, filter, exts);
            }
            System.out.println("[Seashore-cacio] " + outcome
                    + "：file=" + fd.getFile() + " dir=" + fd.getDirectory());
        } finally {
            quietDelete(reqFile(box, id));
            quietDelete(ackFile(box, id));
            quietDelete(respFile(box, id));
        }
        scheduleClose(150L);
    }

    /**
     * 玩家挑选结果作答（教训②）：
     * 读取 → setFile 必须给<b>含后缀全名</b>（游戏拼路径不补后缀）；
     * 保存 → setFile 只给<b>主名</b>（游戏自己补后缀）。
     */
    private static void applyPicked(FileDialog fd, boolean saving, Properties resp) {
        String dir = resp.getProperty("dir");
        String name = resp.getProperty("name");
        String file = resp.getProperty("file");
        if (dir != null && !dir.isEmpty()) {
            try {
                fd.setDirectory(dir);
            } catch (Throwable ignored) {
            }
        }
        try {
            if (saving) {
                if (name != null && !name.trim().isEmpty()) {
                    fd.setFile(name.trim());
                }
            } else {
                String full = file;
                if ((full == null || full.isEmpty()) && name != null && !name.trim().isEmpty()) {
                    String ext = resp.getProperty("ext");
                    full = name.trim() + (ext != null && !ext.isEmpty() ? "." + ext : "");
                }
                if (full != null && !full.isEmpty()) {
                    fd.setFile(full);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static Properties loadProperties(File f) {
        FileInputStream in = null;
        try {
            Properties p = new Properties();
            in = new FileInputStream(f);
            p.load(in);
            return p;
        } catch (Throwable t) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static boolean waitUntil(File f, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (f.isFile()) {
                // 响应件同样先 tmp 后改名，出现即完整；再等一拍的开销不值得
                return true;
            }
            try {
                Thread.sleep(POLL_MS);
            } catch (InterruptedException e) {
                return f.isFile();
            }
        }
        return f.isFile();
    }

    /** 玩家显式取消：清空 file（防游戏预置过通配名），getFile()==null → 游戏跳过。 */
    private static void applyCancel(FileDialog fd) {
        try {
            fd.setFile(null);
        } catch (Throwable ignored) {
        }
    }

    // ---------------- 自动作答（回退路） ----------------

    /** 读=最新匹配文件全名；存=唯一同档沿用主名，否则自动起名（教训①②）。 */
    private static void applyFallback(FileDialog fd, boolean saving,
                                      File dir, FilenameFilter filter, String exts) {
        String name;
        if (saving) {
            String only = onlyMatchingName(dir, filter, exts);
            if (only != null) {
                name = only;
                System.out.println("[Seashore-cacio] 目录里只有一个存档，沿用它：" + name);
            } else {
                name = unusedMainName(dir, exts);
                System.out.println("[Seashore-cacio] 自动起名：" + name);
            }
        } else {
            File newest = newestMatching(dir, filter, exts);
            name = newest == null ? null : newest.getName();
            System.out.println("[Seashore-cacio] 回退取最新存档：" + name);
        }
        try {
            fd.setDirectory(dir.getAbsolutePath());
        } catch (Throwable ignored) {
        }
        if (name != null) {
            try {
                fd.setFile(name);
            } catch (Throwable ignored) {
            }
        }
    }

    /** 目录里匹配规则的文件恰好一个 → 返回其主名（不含后缀），否则 null。 */
    private static String onlyMatchingName(File dir, FilenameFilter filter, String exts) {
        File[] hits = matchingFiles(dir, filter, exts);
        if (hits.length == 1) {
            String n = hits[0].getName();
            int dot = n.lastIndexOf('.');
            return dot > 0 ? n.substring(0, dot) : n;
        }
        return null;
    }

    /** 读取回退：目录里最新的匹配文件。 */
    private static File newestMatching(File dir, FilenameFilter filter, String exts) {
        File best = null;
        for (File f : matchingFiles(dir, filter, exts)) {
            if (best == null || f.lastModified() > best.lastModified()) {
                best = f;
            }
        }
        return best;
    }

    /** 保存回退：不与现有文件重名的主名（世界 / 世界2 …）。 */
    private static String unusedMainName(File dir, String exts) {
        String ext = exts.isEmpty() ? "" : "." + exts.split(",")[0];
        File first = new File(dir, "世界" + ext);
        if (!first.exists()) {
            return "世界";
        }
        for (int i = 2; i < 1000; i++) {
            File candidate = new File(dir, "世界" + i + ext);
            if (!candidate.exists()) {
                return "世界" + i;
            }
        }
        return "世界" + System.currentTimeMillis();
    }

    private static File[] matchingFiles(File dir, FilenameFilter filter, String exts) {
        File[] all = dir.listFiles();
        if (all == null) {
            return new File[0];
        }
        java.util.List<File> out = new java.util.ArrayList<File>();
        for (File f : all) {
            if (!f.isFile()) {
                continue;
            }
            if (filter != null) {
                if (accept(filter, dir, f.getName())) {
                    out.add(f);
                }
                continue;
            }
            if (exts.isEmpty() || hasExt(f.getName(), exts)) {
                out.add(f);
            }
        }
        return out.toArray(new File[out.size()]);
    }

    private static boolean hasExt(String name, String extsCsv) {
        String ext = extOf(name);
        if (ext == null) {
            return false;
        }
        for (String e : extsCsv.split(",")) {
            if (e.equals(ext)) {
                return true;
            }
        }
        return false;
    }

    // ---------------- 后缀探测（泛化 .mine / .mclevel） ----------------

    /** 从 filter 与目录实况提取后缀表，逗号连接；探测不出退回系统属性 era 默认。 */
    private static String probeExts(File dir, FilenameFilter filter) {
        LinkedHashSet<String> exts = new LinkedHashSet<String>();
        File[] all = dir.listFiles();
        if (all != null) {
            for (File f : all) {
                if (!f.isFile()) {
                    continue;
                }
                if (filter != null && !accept(filter, dir, f.getName())) {
                    continue;
                }
                String ext = extOf(f.getName());
                if (ext != null) {
                    exts.add(ext);
                }
            }
        }
        if (exts.isEmpty() && filter != null) {
            // 空目录：拿已知候选后缀试探 filter
            for (String e : KNOWN_EXTS) {
                if (accept(filter, dir, "probe." + e)) {
                    exts.add(e);
                }
            }
        }
        if (exts.isEmpty()) {
            String prop = System.getProperty("seashore.pick.exts");
            if (prop != null) {
                for (String e : prop.split(",")) {
                    String t = e.trim().toLowerCase();
                    if (!t.isEmpty()) {
                        exts.add(t);
                    }
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String e : exts) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(e);
        }
        return sb.toString();
    }

    private static String extOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return null;
        }
        return name.substring(dot + 1).toLowerCase();
    }

    // ---------------- 杂项 ----------------

    private static String resolveDirectory(FileDialog fd) {
        String dir = null;
        try {
            dir = fd.getDirectory();
        } catch (Throwable ignored) {
        }
        if (dir != null && !dir.isEmpty() && new File(dir).isDirectory()) {
            return dir;
        }
        return defaultDirectory();
    }

    /** 教训④：锚定本实例 gameDir（启动器注入）下 saves/ mkdirs 兜底，再退 gameDir/user.home。 */
    private static String defaultDirectory() {
        String base = null;
        try {
            base = System.getProperty("seashore.gamedir");
            if (base == null || base.isEmpty()) {
                base = System.getProperty("user.home");
            }
        } catch (Throwable ignored) {
        }
        if (base == null || base.isEmpty()) {
            return ".";
        }
        File saves = new File(base, "saves");
        if (saves.isDirectory() || saves.mkdirs()) {
            return saves.getAbsolutePath();
        }
        return base;
    }

    private static FilenameFilter safeFilter(FileDialog fd) {
        try {
            return fd.getFilenameFilter();
        } catch (Throwable t) {
            return null;
        }
    }

    private static String safeTitle(FileDialog fd) {
        try {
            String t = fd.getTitle();
            return t == null ? "" : t;
        } catch (Throwable t) {
            return "";
        }
    }

    private static boolean accept(FilenameFilter filter, File dir, String name) {
        try {
            return filter.accept(dir, name);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void quietDelete(File f) {
        try {
            f.delete();
        } catch (Throwable ignored) {
        }
    }

    /**
     * 收场（教训③）：AWT 在 show() 期间会忽略本线程的 setVisible(false)，
     * 必须反射改 Component.visible 字段再 hide()，游戏那边的模态循环才会返回。
     */
    private void scheduleClose(final long delayMs) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ignored) {
                }
                try {
                    Dialog d = (Dialog) getAWTComponent();
                    Field f = Component.class.getDeclaredField("visible");
                    f.setAccessible(true);
                    f.setBoolean(d, false);
                    d.hide();
                    System.out.println("[Seashore-cacio] 已自动收起对话框");
                } catch (Throwable t) {
                    System.out.println("[Seashore-cacio] 收场失败：" + t);
                }
            }
        }, "seashore-cacio-close").start();
    }
}
