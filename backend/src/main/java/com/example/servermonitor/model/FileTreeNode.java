package com.example.servermonitor.model;

import java.util.List;

/**
 * 文件目录树节点
 */
public class FileTreeNode {
    private String name;        // 文件/目录名
    private String path;        // 绝对路径
    private boolean directory;  // 是否目录
    private long size;          // 字节数（目录为0）
    private String lastModified;// 最后修改时间
    private Boolean hasChildren;// 目录是否有子项（懒加载用）
    private List<FileTreeNode> children; // 子节点（depth>1时返回）

    public FileTreeNode() {}

    public FileTreeNode(String name, String path, boolean directory, long size, String lastModified) {
        this.name = name;
        this.path = path;
        this.directory = directory;
        this.size = size;
        this.lastModified = lastModified;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }
    public boolean isDirectory() { return directory; }
    public void setDirectory(boolean directory) { this.directory = directory; }
    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }
    public String getLastModified() { return lastModified; }
    public void setLastModified(String lastModified) { this.lastModified = lastModified; }
    public Boolean getHasChildren() { return hasChildren; }
    public void setHasChildren(Boolean hasChildren) { this.hasChildren = hasChildren; }
    public List<FileTreeNode> getChildren() { return children; }
    public void setChildren(List<FileTreeNode> children) { this.children = children; }
}
