package com.example.servermonitor.controller;

import com.example.servermonitor.model.FileTreeNode;
import com.example.servermonitor.model.PortInfo;
import com.example.servermonitor.model.ProcessInfo;
import com.example.servermonitor.service.FileSystemService;
import com.example.servermonitor.service.SystemService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * REST API：/api/**
 */
@RestController
@RequestMapping("/api")
public class MonitorController {

    private final SystemService systemService;
    private final FileSystemService fileSystemService;

    public MonitorController(SystemService systemService, FileSystemService fileSystemService) {
        this.systemService = systemService;
        this.fileSystemService = fileSystemService;
    }

    /** 系统概览（CPU/内存/负载/运行时间） */
    @GetMapping("/system/overview")
    public Map<String, Object> overview() {
        return systemService.overview();
    }

    /** 进程列表 */
    @GetMapping("/processes")
    public List<ProcessInfo> processes(@RequestParam(defaultValue = "100") int limit,
                                       @RequestParam(defaultValue = "cpu") String sortBy) {
        return systemService.listProcesses(limit, sortBy);
    }

    /** 端口/网络连接列表，listeningOnly=true 只看监听端口 */
    @GetMapping("/ports")
    public List<PortInfo> ports(@RequestParam(defaultValue = "false") boolean listeningOnly) {
        return systemService.listConnections(listeningOnly);
    }

    /** 磁盘根目录列表（Windows盘符 / Linux挂载点） */
    @GetMapping("/fs/roots")
    public List<FileTreeNode> fsRoots() {
        return fileSystemService.listRoots();
    }

    /** 懒加载：获取某目录的直接子项 */
    @GetMapping("/fs/list")
    public List<FileTreeNode> fsList(@RequestParam String path) throws IOException {
        return fileSystemService.listChildren(path);
    }

    /** 一次获取多层目录树 */
    @GetMapping("/fs/tree")
    public FileTreeNode fsTree(@RequestParam String path,
                               @RequestParam(defaultValue = "2") int depth) throws IOException {
        return fileSystemService.buildTree(path, Math.min(Math.max(depth, 1), 5));
    }

    /** 文件/目录属性 */
    @GetMapping("/fs/stat")
    public FileTreeNode fsStat(@RequestParam String path) throws IOException {
        return fileSystemService.stat(path);
    }
}
