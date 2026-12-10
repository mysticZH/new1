package com.example.servermonitor.model;

/**
 * 端口监听 / 网络连接信息
 */
public class PortInfo {
    private String protocol;   // TCP / UDP
    private String localAddress;
    private int localPort;
    private String remoteAddress;
    private int remotePort;
    private String state;      // LISTEN / ESTABLISHED ...
    private int pid;
    private String processName;

    public String getProtocol() { return protocol; }
    public void setProtocol(String protocol) { this.protocol = protocol; }
    public String getLocalAddress() { return localAddress; }
    public void setLocalAddress(String localAddress) { this.localAddress = localAddress; }
    public int getLocalPort() { return localPort; }
    public void setLocalPort(int localPort) { this.localPort = localPort; }
    public String getRemoteAddress() { return remoteAddress; }
    public void setRemoteAddress(String remoteAddress) { this.remoteAddress = remoteAddress; }
    public int getRemotePort() { return remotePort; }
    public void setRemotePort(int remotePort) { this.remotePort = remotePort; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public int getPid() { return pid; }
    public void setPid(int pid) { this.pid = pid; }
    public String getProcessName() { return processName; }
    public void setProcessName(String processName) { this.processName = processName; }
}
