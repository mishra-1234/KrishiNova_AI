package com.krishinova.backend.dto.response;

public class AdminDashboardResponse {

    private long totalUsers;
    private long totalFarmers;
    private long totalAdmins;
    private long totalFarms;
    private long activeUsers;

    public AdminDashboardResponse() {
    }

    public AdminDashboardResponse(
            long totalUsers,
            long totalFarmers,
            long totalAdmins,
            long totalFarms,
            long activeUsers) {
        this.totalUsers = totalUsers;
        this.totalFarmers = totalFarmers;
        this.totalAdmins = totalAdmins;
        this.totalFarms = totalFarms;
        this.activeUsers = activeUsers;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getTotalFarmers() {
        return totalFarmers;
    }

    public void setTotalFarmers(long totalFarmers) {
        this.totalFarmers = totalFarmers;
    }

    public long getTotalAdmins() {
        return totalAdmins;
    }

    public void setTotalAdmins(long totalAdmins) {
        this.totalAdmins = totalAdmins;
    }

    public long getTotalFarms() {
        return totalFarms;
    }

    public void setTotalFarms(long totalFarms) {
        this.totalFarms = totalFarms;
    }

    public long getActiveUsers() {
        return activeUsers;
    }

    public void setActiveUsers(long activeUsers) {
        this.activeUsers = activeUsers;
    }
}
