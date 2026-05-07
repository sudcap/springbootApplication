package com.example.demo;

import com.sun.management.OperatingSystemMXBean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.management.ManagementFactory;

/**
 * Utility class for collecting real system metrics
 */
public class SystemMetrics {

    private static final Logger logger = LoggerFactory.getLogger(SystemMetrics.class);

    /**
     * Get CPU usage percentage (JVM/System level)
     * @return CPU usage as percentage (0-100)
     */
    public static double getCpuUsage() {
        try {
            OperatingSystemMXBean osBean = 
                (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            double cpu = osBean.getSystemCpuLoad() * 100;
            return Math.min(100, Math.max(0, cpu)); // Clamp between 0-100
        } catch (Exception e) {
            logger.warn("Failed to get CPU usage", e);
            return 0;
        }
    }

    /**
     * Get Memory usage percentage (System level)
     * @return Memory usage as percentage (0-100)
     */
    public static double getMemoryUsage() {
        try {
            OperatingSystemMXBean osBean = 
                (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            
            long totalMemory = osBean.getTotalPhysicalMemorySize();
            long freeMemory = osBean.getFreePhysicalMemorySize();
            long usedMemory = totalMemory - freeMemory;
            
            double memory = (usedMemory * 100.0) / totalMemory;
            return Math.min(100, Math.max(0, memory)); // Clamp between 0-100
        } catch (Exception e) {
            logger.warn("Failed to get Memory usage", e);
            return 0;
        }
    }

    /**
     * Get Pod name from environment
     * @return Pod name (from HOSTNAME or POD_NAME env var)
     */
    public static String getPodName() {
        String podName = System.getenv("POD_NAME");
        if (podName == null || podName.isEmpty()) {
            podName = System.getenv("HOSTNAME");
        }
        if (podName == null || podName.isEmpty()) {
            podName = "local";
        }
        return podName;
    }

    /**
     * Determine event type based on error and latency
     * @param error whether request failed
     * @param latency request latency in ms
     * @return event type string
     */
    public static String determineEventType(boolean error, long latency) {
        if (error) {
            return "error";
        } else if (latency > 1000) {
            return "latency";
        } else if (latency > 100) {
            return "warning";
        } else {
            return "performance";
        }
    }
}
