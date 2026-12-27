package javax.swing;

import java.awt.Component;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileView;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * ★ Seashore 批 D · Swing 线替身（覆盖 JDK rt.jar 里的 javax.swing.JFileChooser，
 * 走 -Xbootclasspath/p 通道，与 AWT 线的 CacioFileDialogPeer 替身并列）。
 *
 * <p><b>为什么需要它</b>（本窗翻案，案卷 §8.9 旧结论「0.30 用 AWT FileDialog」错误）：
 * classic c0.30 的离线存读档走的是 <b>Swing {@code JFileChooser}</b>——见
 * {@code com.mojang.minecraft.gui.LoadLevelScreenThread}：
 * {@code new JFileChooser()} → {@code setFileFilter(new FileNameExtensionFilter("Minecraft levels", "mine"))}
 * → {@code showSaveDialog/showOpenDialog} → {@code getSelectedFile()}。
 * 它<b>不经过</b> AWT FileDialog 的 {@code CacioFileDialogPeer}，所以只挂 AWT 线时
 * c0.30 点「Save/Load file...」全程静默（peer 类根本没被加载、信箱零请求）。
 *
 * <p><b>同样替游戏作答</b>：c0.30 拿 {@code getSelectedFile()} 之后自己写盘/读盘
 * （{@code levelIo.save/load}）。Swing 选择器在安卓 cacio 下同样画不出来，
 * 故本替身不弹任何界面，直接：
 * <ol>
 *   <li><b>filemanager 挑选面（首选）</b>：向启动器文件信箱写
 *       {@code req-<id>.properties}，游戏进程 watcher 拉起 ZL2 filemanager 挑选模式
 *       （选目录+主名），回写 {@code resp-<id>.properties}，本类轮询收到后
 *       {@code setSelectedFile(含后缀全名)} 并返回 APPROVE_OPTION。
 *       无 ack / 超时 → 回退自动作答（fail-open）；显式取消 → 返回 CANCEL_OPTION。</li>
 *   <li><b>自动作答（回退）</b>：读=目录内匹配最新文件；存=唯一同档沿用，
 *       否则「世界 / 世界2 …」。</li>
 * </ol>
 *
 * <p><b>后缀来源比 AWT 线干净</b>：c0.30 用 {@link FileNameExtensionFilter}，
 * 直接 {@code getExtensions()} 拿到 "mine"，无需像 AWT 线那样拿 FilenameFilter
 * 黑盒探测。
 *
 * <p><b>save/load 都返回含后缀全名</b>：c0.30 保存路
 * {@code SaveLevelScreen.loadLevel(File)} 有 {@code if(!name.endsWith(".mine")) +".mine"}
 * 的幂等补后缀检查，读取路 {@code LoadLevelScreen.loadLevel(File)} 直接用全名——
 * 故本替身两种模式都把带后缀的完整 {@link File} 交给 {@code setSelectedFile}，
 * 既不会被双补后缀，读取也能直接命中。
 *
 * <p><b>API 面</b>：只实现 c0.30 实际用到的方法 + 常见 JFileChooser 接口，
 * 避免游戏内其它 Swing 代码触发 NoSuchMethodError。纯内存替身，不建 UI、不阻塞
 * 除轮询外的任何资源。
 */
public class JFileChooser implements java.io.Serializable {
    public static final int APPROVE_OPTION = 0;
    public static final int CANCEL_OPTION = 1;
    public static final int ERROR_OPTION = -1;
    public static final int OPEN_DIALOG = 0;
    public static final int SAVE_DIALOG = 1;
    public static final int CUSTOM_DIALOG = 2;
    public static final int FILES_ONLY = 1;
    public static final int DIRECTORIES_ONLY = 2;
    public static final int FILES_AND_DIRECTORIES = 3;
    public static final int APPROVE_SELECTION = 0;
    public static final int CANCEL_SELECTION = 1;

    private static final long ACK_TIMEOUT_MS = 4000L;
    private static final long RESP_TIMEOUT_MS = 180000L;
    private static final long POLL_MS = 300L;
    private static final String DEFAULT_WORLD = "世界";

    private transient File currentDirectory;
    private File selectedFile;
    private File[] selectedFiles;
    private FileFilter fileFilter;
    private String dialogTitle;
    private int dialogType = OPEN_DIALOG;
    private int fileSelectionMode = FILES_ONLY;
    private boolean multiSelectionEnabled;
    private boolean acceptAllFileFilterUsed = true;
    private boolean fileHidingEnabled;

    public JFileChooser() {
    }

    public JFileChooser(String currentDirectoryPath) {
        if (currentDirectoryPath != null) {
            this.currentDirectory = new File(currentDirectoryPath);
        }
    }

    public JFileChooser(File currentDirectory) {
        this.currentDirectory = currentDirectory;
    }

    public JFileChooser(FileView view) {
    }

    public JFileChooser(File currentDirectory, FileView view) {
        this.currentDirectory = currentDirectory;
    }

    public JFileChooser(String currentDirectoryPath, FileView view) {
        if (currentDirectoryPath != null) {
            this.currentDirectory = new File(currentDirectoryPath);
        }
    }

    // ---------------- 属性读写 ----------------

    public void setDialogTitle(String dialogTitle) {
        this.dialogTitle = dialogTitle;
    }

    public String getDialogTitle() {
        return dialogTitle;
    }

    public void setDialogType(int dialogType) {
        this.dialogType = dialogType;
    }

    public int getDialogType() {
        return dialogType;
    }

    public void setCurrentDirectory(File dir) {
        this.currentDirectory = dir;
    }

    public File getCurrentDirectory() {
        return currentDirectory;
    }

    public void setFileFilter(FileFilter filter) {
        this.fileFilter = filter;
    }

    public FileFilter getFileFilter() {
        return fileFilter;
    }

    public void setAcceptAllFileFilterUsed(boolean b) {
        this.acceptAllFileFilterUsed = b;
    }

    public boolean isAcceptAllFileFilterUsed() {
        return acceptAllFileFilterUsed;
    }

    public void setMultiSelectionEnabled(boolean b) {
        this.multiSelectionEnabled = b;
    }

    public boolean isMultiSelectionEnabled() {
        return multiSelectionEnabled;
    }

    public void setFileSelectionMode(int mode) {
        this.fileSelectionMode = mode;
    }

    public int getFileSelectionMode() {
        return fileSelectionMode;
    }

    public void setFileHidingEnabled(boolean b) {
        this.fileHidingEnabled = b;
    }

    public boolean isFileHidingEnabled() {
        return fileHidingEnabled;
    }

    public void setSelectedFile(File file) {
        this.selectedFile = file;
        this.selectedFiles = file == null ? null : new File[]{file};
    }

    public File getSelectedFile() {
        return selectedFile;
    }

    public void setSelectedFiles(File[] files) {
        this.selectedFiles = files;
        this.selectedFile = (files != null && files.length > 0) ? files[0] : null;
    }

    public File[] getSelectedFiles() {
        return selectedFiles;
    }

    public void ensureFileIsVisible(File f) {
    }

    public void updateUI() {
    }

    public JRootPane getRootPane() {
        return null;
    }

    public javax.swing.Action[] getActions() {
        return new javax.swing.Action[0];
    }

    public void setAccessory(JPanel panel) {
    }

    public JComponent getAccessory() {
        return null;
    }

    public void setApproveButtonMnemonic(int k) {
    }

    public void addPropertyChangeListener(java.beans.PropertyChangeListener l) {
    }

    public void addPropertyChangeListener(String propertyName, java.beans.PropertyChangeListener l) {
    }

    public void removePropertyChangeListener(java.beans.PropertyChangeListener l) {
    }

    public void removePropertyChangeListener(String propertyName, java.beans.PropertyChangeListener l) {
    }

    public void cancelSelection() {
        this.selectedFile = null;
    }

    public void approveSelection() {
    }

    // ---------------- 核心：替游戏作答 ----------------

    public int showOpenDialog(Component parent) {
        dialogType = OPEN_DIALOG;
        return doDialog(parent, false);
    }

    public int showSaveDialog(Component parent) {
        dialogType = SAVE_DIALOG;
        return doDialog(parent, true);
    }

    public int showDialog(Component parent, String mode) {
        boolean saving = mode != null && mode.toLowerCase().contains("save");
        dialogType = saving ? SAVE_DIALOG : OPEN_DIALOG;
        return doDialog(parent, saving);
    }

    private int doDialog(Component parent, boolean saving) {
        File dir = resolveDirectory();
        String exts = extractExts();
        System.out.println("[Seashore-swing] JFileChooser " + (saving ? "保存" : "读取")
                + " dir=" + dir + " exts=" + exts);

        long id = System.currentTimeMillis();
        File box = mailboxDir();
        boolean asked = box != null && writeRequest(box, id, saving, dir, exts);
        if (asked) {
            Properties resp = awaitResponse(box, id);
            if (resp != null && "1".equals(resp.getProperty("cancel"))) {
                // 显式取消尊重玩家意图（游戏侧仅 APPROVE 才消费选中文件）
                cleanup(box, id);
                setSelectedFile(null);
                System.out.println("[Seashore-swing] 玩家取消");
                return CANCEL_OPTION;
            }
            if (resp != null) {
                File picked = applyPicked(saving, resp, dir, exts);
                cleanup(box, id);
                if (picked != null) {
                    setSelectedFile(picked);
                    System.out.println("[Seashore-swing] 玩家作答：" + picked.getName());
                    return APPROVE_OPTION;
                }
            } else {
                cleanup(box, id);
            }
            System.out.println("[Seashore-swing] 挑选缺席/超时，回退自动作答");
        }
        // 回退自动作答
        File answer = saving ? fallbackSave(dir, exts) : fallbackLoad(dir, exts);
        if (answer == null) {
            return CANCEL_OPTION;
        }
        setSelectedFile(answer);
        System.out.println("[Seashore-swing] 自动作答：" + answer.getName());
        return APPROVE_OPTION;
    }

    /** 玩家挑选结果 → 含后缀全名 File（save/load 都补全，见类注释）。 */
    private File applyPicked(boolean saving, Properties resp, File dir, String exts) {
        String d = resp.getProperty("dir");
        File baseDir = (d != null && !d.isEmpty()) ? new File(d) : dir;
        String file = resp.getProperty("file");
        String name = resp.getProperty("name");
        String ext = resp.getProperty("ext");
        if (file != null && !file.isEmpty()) {
            return new File(baseDir, file);
        }
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        name = name.trim();
        String useExt = (ext != null && !ext.isEmpty()) ? ext : firstExt(exts);
        if (useExt != null && !name.toLowerCase().endsWith("." + useExt.toLowerCase())) {
            name = name + "." + useExt;
        }
        return new File(baseDir, name);
    }

    // ---------------- 信箱协议（与 AWT 线同构） ----------------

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

    private static boolean writeRequest(File box, long id, boolean saving, File dir, String exts) {
        try {
            Properties p = new Properties();
            p.setProperty("mode", saving ? "save" : "load");
            p.setProperty("dir", dir.getAbsolutePath());
            p.setProperty("exts", exts);
            p.setProperty("title", "swing");
            File tmp = new File(box, "req-" + id + ".properties.tmp");
            Writer w = new OutputStreamWriter(new FileOutputStream(tmp), "UTF-8");
            try {
                p.store(w, "seashore swing pick request");
            } finally {
                w.close();
            }
            File target = new File(box, "req-" + id + ".properties");
            if (!tmp.renameTo(target)) {
                tmp.delete();
                return target.exists();
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Properties awaitResponse(File box, long id) {
        File ack = new File(box, "ack-" + id + ".properties");
        if (!waitUntil(ack, ACK_TIMEOUT_MS)) {
            return null;
        }
        File resp = new File(box, "resp-" + id + ".properties");
        if (!waitUntil(resp, RESP_TIMEOUT_MS)) {
            return null;
        }
        FileInputStream in = null;
        try {
            Properties p = new Properties();
            in = new FileInputStream(resp);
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

    private static void cleanup(File box, long id) {
        quietDelete(new File(box, "req-" + id + ".properties"));
        quietDelete(new File(box, "ack-" + id + ".properties"));
        quietDelete(new File(box, "resp-" + id + ".properties"));
    }

    private static boolean waitUntil(File f, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (f.isFile()) {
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

    private static void quietDelete(File f) {
        try {
            f.delete();
        } catch (Throwable ignored) {
        }
    }

    // ---------------- 后缀 / 目录 / 回退 ----------------

    /** 从 FileNameExtensionFilter 直接取后缀；拿不到退系统属性 era 默认。 */
    private String extractExts() {
        LinkedHashSet<String> exts = new LinkedHashSet<String>();
        if (fileFilter instanceof FileNameExtensionFilter) {
            String[] arr = ((FileNameExtensionFilter) fileFilter).getExtensions();
            if (arr != null) {
                for (String e : arr) {
                    if (e != null && !e.trim().isEmpty()) {
                        exts.add(e.trim().toLowerCase());
                    }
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

    private File resolveDirectory() {
        if (currentDirectory != null && currentDirectory.isDirectory()) {
            return currentDirectory;
        }
        String base = null;
        try {
            base = System.getProperty("seashore.gamedir");
            if (base == null || base.isEmpty()) {
                base = System.getProperty("user.home");
            }
        } catch (Throwable ignored) {
        }
        if (base == null || base.isEmpty()) {
            return new File(".");
        }
        // 目录语义两线统一：本实例 gameDir（启动器注入，隔离实例不串台）下 saves/
        // mkdirs 兜底，再退 gameDir。落点本身不敏感（filemanager 可导航）。
        File saves = new File(base, "saves");
        if (saves.isDirectory() || saves.mkdirs()) {
            return saves;
        }
        return new File(base);
    }

    /** 读取回退：目录内匹配最新文件（全名 File）。 */
    private static File fallbackLoad(File dir, String exts) {
        File best = null;
        for (File f : matchingFiles(dir, exts)) {
            if (best == null || f.lastModified() > best.lastModified()) {
                best = f;
            }
        }
        return best;
    }

    /** 保存回退：唯一同档沿用，否则「世界/世界2…」，返回含后缀全名 File。 */
    private static File fallbackSave(File dir, String exts) {
        String ext = firstExt(exts);
        File[] hits = matchingFiles(dir, exts);
        if (hits.length == 1) {
            return hits[0];
        }
        String suffix = ext == null ? "" : "." + ext;
        File first = new File(dir, DEFAULT_WORLD + suffix);
        if (!first.exists()) {
            return first;
        }
        for (int i = 2; i < 1000; i++) {
            File candidate = new File(dir, DEFAULT_WORLD + i + suffix);
            if (!candidate.exists()) {
                return candidate;
            }
        }
        return new File(dir, DEFAULT_WORLD + System.currentTimeMillis() + suffix);
    }

    private static File[] matchingFiles(File dir, String exts) {
        File[] all = dir.listFiles();
        if (all == null) {
            return new File[0];
        }
        List<File> out = new ArrayList<File>();
        for (File f : all) {
            if (!f.isFile()) {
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

    private static String firstExt(String extsCsv) {
        if (extsCsv == null || extsCsv.isEmpty()) {
            return null;
        }
        String e = extsCsv.split(",")[0].trim();
        return e.isEmpty() ? null : e;
    }

    private static String extOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return null;
        }
        return name.substring(dot + 1).toLowerCase();
    }
}
