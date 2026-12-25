
package com.growfollowers.user.dto;

public class DashboardStatsResponse {

    private long totalUsers;
    private long totalNormalUsers;
    private long totalAdmins;
    private long activeUsers;
    private long inactiveUsers;

    public DashboardStatsResponse(
            long totalUsers,
            long totalNormalUsers,
            long totalAdmins,
            long activeUsers,
            long inactiveUsers) {

        this.totalUsers = totalUsers;
        this.totalNormalUsers = totalNormalUsers;
        this.totalAdmins = totalAdmins;
        this.activeUsers = activeUsers;
        this.inactiveUsers = inactiveUsers;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public long getTotalNormalUsers() {
        return totalNormalUsers;
    }

    public long getTotalAdmins() {
        return totalAdmins;
    }

    public long getActiveUsers() {
        return activeUsers;
    }

    public long getInactiveUsers() {
        return inactiveUsers;
    }
}
