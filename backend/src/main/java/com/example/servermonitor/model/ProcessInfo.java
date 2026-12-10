package com.example.servermonitor.model;

/**
 * 进程信息
 */
public class ProcessInfo {
    private int pid;
    private String name;
    private String user;
    private double cpuUsagePercent;   // CPU占用百分比
    private long memoryBytes;         // 常驻内存 RSS
    private double memoryPercent;     // 内存占用百分比
    private String state;             // 状态
    private long startTimeMillis;     // 启动时间戳
    private String commandLine;       // 完整命令行

    public int getPid() { return pid; }
    public void setPid(int pid) { this.pid = pid; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUser() { return user; }
    public void setUser(String user) { this.user = user; }
    public double getCpuUsagePercent() { return cpuUsagePercent; }
    public void setCpuUsagePercent(double cpuUsagePercent) { this.cpuUsagePercent = cpuUsagePercent; }
    public long getMemoryBytes() { return memoryBytes; }
    public void setMemoryBytes(long memoryBytes) { this.memoryBytes = memoryBytes; }
    public double getMemoryPercent() { return memoryPercent; }
    public void setMemoryPercent(double memoryPercent) { this.memoryPercent = memoryPercent; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public long getStartTimeMillis() { return startTimeMillis; }
    public void setStartTimeMillis(long startTimeMillis) { this.startTimeMillis = startTimeMillis; }
    public String getCommandLine() { return commandLine; }
    public void setCommandLine(String commandLine) { this.commandLine = commandLine; }
}
