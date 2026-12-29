
package com.monitor;

import java.util.HashMap;
import java.util.Map;

import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.software.os.FileSystem;
import oshi.software.os.OSFileStore;
import oshi.software.os.OperatingSystem;

public class SystemMonitorService {

    private final SystemInfo systemInfo;
    private final CentralProcessor processor;
    private final GlobalMemory memory;
    private final OperatingSystem operatingSystem;

    public SystemMonitorService() {

        systemInfo = new SystemInfo();

        processor = systemInfo.getHardware().getProcessor();
        memory = systemInfo.getHardware().getMemory();
        operatingSystem = systemInfo.getOperatingSystem();
    }

    public Map<String, Object> getSystemInfo() {

        Map<String, Object> info = new HashMap<>();

        try {

            // ==============================
            // CPU INFORMATION
            // ==============================

            double cpuUsage =
                    processor.getSystemCpuLoad(1000) * 100;

            info.put("cpuUsage", round(cpuUsage));
            info.put("cpuName", processor.getProcessorIdentifier()
                    .getName());
            info.put("cpuCores", processor.getLogicalProcessorCount());
            info.put("physicalCores", processor.getPhysicalProcessorCount());

            // ==============================
            // RAM INFORMATION
            // ==============================

            long totalMemory = memory.getTotal();
            long availableMemory = memory.getAvailable();
            long usedMemory = totalMemory - availableMemory;

            double memoryUsage = totalMemory > 0
                    ? (double) usedMemory / totalMemory * 100
                    : 0;

            info.put("totalRAM", toGB(totalMemory));
            info.put("usedRAM", toGB(usedMemory));
            info.put("availableRAM", toGB(availableMemory));
            info.put("memoryUsage", round(memoryUsage));

            // ==============================
            // DISK INFORMATION
            // ==============================

            long totalDisk = 0;
            long availableDisk = 0;

            FileSystem fileSystem =
                    operatingSystem.getFileSystem();

            for (OSFileStore store : fileSystem.getFileStores()) {

                long storeTotal = store.getTotalSpace();
                long storeAvailable = store.getUsableSpace();

                totalDisk += storeTotal;
                availableDisk += storeAvailable;
            }

            long usedDisk = totalDisk - availableDisk;

            double diskUsage = totalDisk > 0
                    ? (double) usedDisk / totalDisk * 100
                    : 0;

            info.put("totalDisk", toGB(totalDisk));
            info.put("usedDisk", toGB(usedDisk));
            info.put("availableDisk", toGB(availableDisk));
            info.put("diskUsage", round(diskUsage));

            // ==============================
            // OPERATING SYSTEM INFORMATION
            // ==============================

            info.put("osName", operatingSystem.getFamily());

            info.put("osManufacturer",
                    operatingSystem.getManufacturer());

            info.put("osVersion",
                    operatingSystem.getVersionInfo().getVersion());

            info.put("osArchitecture",
                    System.getProperty("os.arch"));

            info.put("hostname",
                    operatingSystem.getNetworkParams().getHostName());

            // ==============================
            // SYSTEM UPTIME
            // ==============================

            long uptime = operatingSystem.getSystemUptime();

            info.put("uptimeSeconds", uptime);
            info.put("uptimeHours",
                    round(uptime / 3600.0));

            // ==============================
            // SYSTEM STATUS
            // ==============================

            info.put("status", "Online");

        } catch (Exception e) {

            info.put("status", "Error");
            info.put("error", e.getMessage());

        }

        return info;
    }

    // ==============================
    // CONVERT BYTES TO GB
    // ==============================

    private double toGB(long bytes) {

        return Math.round(
                (bytes / (1024.0 * 1024 * 1024)) * 100.0
        ) / 100.0;
    }

    // ==============================
    // ROUND DECIMAL VALUES
    // ==============================

    private double round(double value) {

        return Math.round(value * 100.0) / 100.0;
    }
}
