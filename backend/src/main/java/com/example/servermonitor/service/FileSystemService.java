package com.example.servermonitor.service;

import com.example.servermonitor.model.FileTreeNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 文件目录树服务：支持懒加载（单层展开）与限制白名单根路径
 */
@Service
public class FileSystemService {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    @Value("${monitor.allowed-roots:}")
    private String allowedRootsRaw;

    @Value("${monitor.max-tree-nodes:5000}")
    private int maxTreeNodes;

    /** 列出磁盘/挂载点，作为目录树的顶层入口 */
    public List<FileTreeNode> listRoots() {
        List<FileTreeNode> roots = new ArrayList<>();
        File[] files = File.listRoots();
        if (files != null) {
            for (File f : files) {
                FileTreeNode node = toNode(f);
                node.setName(displayRootName(f));
                roots.add(node);
            }
        }
        return roots;
    }

    private String displayRootName(File f) {
        try {
            String fs = f.getUsableSpace() > 0 || f.getTotalSpace() > 0 ? f.getAbsolutePath() : "";
            return fs.isEmpty() ? f.getPath() : f.getPath();
        } catch (Exception e) {
            return f.getPath();
        }
    }

    /** 获取指定目录的子节点（懒加载一层） */
    public List<FileTreeNode> listChildren(String path) throws IOException {
        File dir = checkAndResolve(path);
        if (!dir.isDirectory()) {
            throw new IOException("不是目录: " + path);
        }
        File[] children = dir.listFiles();
        if (children == null) {
            throw new IOException("无权限访问或路径不存在: " + path);
        }
        List<FileTreeNode> nodes = new ArrayList<>();
        // 目录在前，按名称排序
        Arrays.sort(children, Comparator
                .comparing((File f) -> !f.isDirectory())
                .thenComparing(f -> f.getName().toLowerCase()));
        for (File f : children) {
            nodes.add(toNode(f));
        }
        return nodes;
    }

    /** 递归获取多层目录树（受 maxTreeNodes 限制） */
    public FileTreeNode buildTree(String path, int depth) throws IOException {
        File root = checkAndResolve(path);
        FileTreeNode rootNode = toNode(root);
        AtomicInteger counter = new AtomicInteger(0);
        fillChildren(rootNode, root, depth, counter);
        return rootNode;
    }

    private void fillChildren(FileTreeNode node, File file, int remainingDepth, AtomicInteger counter) {
        if (remainingDepth <= 0 || !file.isDirectory()) return;
        File[] children = file.listFiles();
        if (children == null) return;
        Arrays.sort(children, Comparator
                .comparing((File f) -> !f.isDirectory())
                .thenComparing(f -> f.getName().toLowerCase()));
        List<FileTreeNode> list = new ArrayList<>();
        for (File f : children) {
            if (counter.incrementAndGet() > maxTreeNodes) break;
            FileTreeNode child = toNode(f);
            list.add(child);
            fillChildren(child, f, remainingDepth - 1, counter);
        }
        node.setChildren(list);
    }

    /** 文件基本属性 */
    public FileTreeNode stat(String path) throws IOException {
        return toNode(checkAndResolve(path));
    }

    private File checkAndResolve(String path) throws IOException {
        if (path == null || path.isBlank()) {
            throw new IOException("路径不能为空");
        }
        File file = new File(path).getCanonicalFile();
        if (!file.exists()) {
            throw new IOException("路径不存在: " + file.getPath());
        }
        // 白名单校验
        List<String> allowed = allowedRoots();
        if (!allowed.isEmpty()) {
            boolean ok = allowed.stream().anyMatch(r ->
                    file.getPath().equals(r) || file.getPath().startsWith(r + File.separator) || r.equals("/"));
            if (!ok) {
                throw new IOException("路径不在允许的白名单范围内: " + file.getPath());
            }
        }
        return file;
    }

    private List<String> allowedRoots() {
        List<String> result = new ArrayList<>();
        if (allowedRootsRaw != null && !allowedRootsRaw.isBlank()) {
            for (String s : allowedRootsRaw.split(",")) {
                String t = s.trim();
                if (!t.isEmpty()) {
                    try {
                        result.add(new File(t).getCanonicalPath());
                    } catch (IOException ignored) {}
                }
            }
        }
        return result;
    }

    private FileTreeNode toNode(File f) {
        boolean isDir = f.isDirectory();
        FileTreeNode node = new FileTreeNode(
                f.getName().isEmpty() ? f.getPath() : f.getName(),
                f.getAbsolutePath(),
                isDir,
                isDir ? 0 : f.length(),
                FMT.format(Instant.ofEpochMilli(f.lastModified())));
        if (isDir) {
            File[] sub = f.listFiles();
            node.setHasChildren(sub != null && sub.length > 0);
        }
        return node;
    }
}
