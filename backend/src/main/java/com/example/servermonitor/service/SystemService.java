package com.example.servermonitor.service;

import com.example.servermonitor.model.PortInfo;
import com.example.servermonitor.model.ProcessInfo;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.software.os.InternetProtocolStats;
import oshi.software.os.OperatingSystem;
import oshi.software.os.OSProcess;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统信息 / 进程 / 端口服务（基于 OSHI）
 */
@Service
public class SystemService {

    private final SystemInfo systemInfo = new SystemInfo();
    private final OperatingSystem os = systemInfo.getOperatingSystem();
    private final CentralProcessor processor = systemInfo.getHardware().getProcessor();

    private long[] prevTicks = processor.getSystemCpuLoadTicks();

    /** 概览：CPU、内存、负载、运行时间等 */
    public Map<String, Object> overview() {
        Map<String, Object> map = new LinkedHashMap<>();
        double cpuLoad = processor.getSystemCpuLoadBetweenTicks(prevTicks) * 100;
        prevTicks = processor.getSystemCpuLoadTicks();

        GlobalMemory memory = systemInfo.getHardware().getMemory();

        map.put("osName", os.getFamily() + " " + os.getVersionInfo());
        map.put("hostname", systemInfo.getHardware().getComputerSystem().getModel());
        map.put("cpuCores", processor.getLogicalProcessorCount());
        map.put("cpuUsagePercent", round(cpuLoad));
        map.put("memTotalBytes", memory.getTotal());
        map.put("memUsedBytes", memory.getTotal() - memory.getAvailable());
        map.put("memUsagePercent", memory.getTotal() == 0 ? 0
                : round((double) (memory.getTotal() - memory.getAvailable()) / memory.getTotal() * 100));
        map.put("uptimeSeconds", os.getSystemUptime());
        map.put("processCount", os.getProcessCount());
        map.put("threadCount", os.getThreadCount());
        double[] load = processor.getSystemLoadAverage(3);
        map.put("load1", load[0] >= 0 ? round(load[0]) : null);
        map.put("load5", load.length > 1 && load[1] >= 0 ? round(load[1]) : null);
        map.put("load15", load.length > 2 && load[2] >= 0 ? round(load[2]) : null);
        return map;
    }

    /** 进程列表，默认按CPU占用降序 */
    public List<ProcessInfo> listProcesses(int limit, String sortBy) {
        Comparator<OSProcess> comparator = "memory".equalsIgnoreCase(sortBy)
                ? Comparator.comparingLong(OSProcess::getResidentSetSize).reversed()
                : Comparator.comparingDouble(OSProcess::getProcessCpuLoadCumulative).reversed();
        List<OSProcess> procs = os.getProcesses(p -> true, comparator, limit <= 0 ? 100 : limit);
        long totalMem = systemInfo.getHardware().getMemory().getTotal();

        List<ProcessInfo> result = new ArrayList<>();
        for (OSProcess p : procs) {
            ProcessInfo info = new ProcessInfo();
            info.setPid(p.getProcessID());
            info.setName(p.getName());
            info.setUser(p.getUser());
            // getProcessCpuLoadBetweenTicks(prev, now) 需要两次采样，这里用累计值近似
            double cpu = p.getProcessCpuLoadCumulative();
            info.setCpuUsagePercent(round(cpu));
            info.setMemoryBytes(p.getResidentSetSize());
            info.setMemoryPercent(totalMem == 0 ? 0 : round((double) p.getResidentSetSize() / totalMem * 100));
            info.setState(p.getState() == null ? "" : p.getState().toString());
            info.setStartTimeMillis(p.getStartTime());
            info.setCommandLine(truncate(p.getCommandLine(), 500));
            result.add(info);
        }
        return result;
    }

    /** 网络连接/端口列表 */
    public List<PortInfo> listConnections(boolean listeningOnly) {
        Map<Integer, String> pidNameCache = new HashMap<>();
        List<PortInfo> result = new ArrayList<>();
        for (InternetProtocolStats.IPConnection c : os.getInternetProtocolStats().getConnections()) {
            boolean isUdp = "UDP".equalsIgnoreCase(c.getType());
            boolean isListen = c.getState() == InternetProtocolStats.TcpState.LISTEN;
            if (listeningOnly && !isUdp && !isListen) {
                continue;
            }
            PortInfo info = new PortInfo();
            info.setProtocol(isUdp ? "UDP" : "TCP");
            info.setLocalAddress(bytesToIp(c.getLocalAddress()));
            info.setLocalPort(c.getLocalPort());
            info.setRemoteAddress(bytesToIp(c.getForeignAddress()));
            info.setRemotePort(c.getForeignPort());
            info.setState(c.getState() == null ? "" : c.getState().toString());
            int pid = c.getowningProcessId();
            info.setPid(pid);
            info.setProcessName(pidNameCache.computeIfAbsent(pid, id -> {
                OSProcess p = os.getProcess(id);
                return p == null ? "" : p.getName();
            }));
            result.add(info);
        }
        return result;
    }

    private String bytesToIp(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return "*";
        try {
            return InetAddress.getByAddress(bytes).getHostAddress();
        } catch (Exception e) {
            return "*";
        }
    }

    private double round(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }
}
