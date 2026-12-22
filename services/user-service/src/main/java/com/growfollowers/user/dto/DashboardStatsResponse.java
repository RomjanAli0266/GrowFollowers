
package com.growfollowers.user.dto;

public class DashboardStatsResponse {

    private long totalUsers;
    private long totalNormalUsers;
    private long totalAdmins;

    public DashboardStatsResponse(
            long totalUsers,
            long totalNormalUsers,
            long totalAdmins) {

        this.totalUsers = totalUsers;
        this.totalNormalUsers = totalNormalUsers;
        this.totalAdmins = totalAdmins;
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
}
