
import { test, expect } from "@playwright/test";

const accountId = 9;

const today = new Date();
const recentDate = new Date(today);
recentDate.setDate(today.getDate() - 2);

const dashboardData = {
  accountPerformances: [
    {
      socialAccountId: accountId,
      platform: "FACEBOOK",
      followers: 415,
      totalLikes: 120,
      totalViews: 2500,
      recordedAt: recentDate.toISOString(),
    },
  ],
};

const summaryData = {
  totalFollowers: 415,
  totalFollowing: 531,
  totalPosts: 41,
  totalLikes: 120,
  totalViews: 2500,
  totalComments: 35,
  totalShares: 18,
  totalSnapshots: 12,
};

const platformData = [
  {
    platform: "FACEBOOK",
    followers: 415,
    following: 531,
    totalPosts: 41,
    totalLikes: 120,
    totalViews: 2500,
  },
];

const historyData = [
  {
    recordedAt: recentDate.toISOString(),
    followers: 415,
  },
  {
    recordedAt: new Date(
      recentDate.getTime() - 24 * 60 * 60 * 1000
    ).toISOString(),
    followers: 410,
  },
];

async function setupAnalytics(page, options = {}) {
  const {
    dashboard = dashboardData,
    summary = summaryData,
    platforms = platformData,
    history = historyData,
    dashboardStatus = 200,
    onDashboardRequest = () => {},
  } = options;

  await page.addInitScript(() => {
    localStorage.setItem("accessToken", "playwright-test-token");

    localStorage.setItem(
      "user",
      JSON.stringify({
        userId: 4,
        fullName: "Playwright User",
        email: "test@example.com",
        role: "USER",
      })
    );
  });

  await page.route("**/api/analytics/**", async (route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;

    if (path === "/api/analytics/dashboard") {
      onDashboardRequest();

      await route.fulfill({
        status: dashboardStatus,
        contentType: "application/json",
        body:
          dashboardStatus === 200
            ? JSON.stringify(dashboard)
            : JSON.stringify({
                message: "Analytics service unavailable",
              }),
      });
      return;
    }

    if (path === "/api/analytics/summary") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(summary),
      });
      return;
    }

    if (path === "/api/analytics/platform-comparison") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(platforms),
      });
      return;
    }

    if (path === `/api/analytics/account/${accountId}/history`) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(history),
      });
      return;
    }

    if (path.startsWith("/api/analytics/export/")) {
      await route.fulfill({
        status: 200,
        contentType: "application/octet-stream",
        body: "Playwright analytics export",
      });
      return;
    }

    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify([]),
    });
  });

  await page.goto("/analytics");
}

test.describe("Analytics", () => {
  test("should display analytics dashboard", async ({ page }) => {
    await setupAnalytics(page);

    await expect(
      page.locator(".analytics-header h1")
    ).toBeVisible();

    await expect(
      page.locator(".analytics-stats-grid .analytics-stat-card")
    ).toHaveCount(8);

    await expect(
      page.locator(".analytics-stat-card").filter({
        hasText: "415",
      })
    ).toBeVisible();
  });

  test("should display platform performance data", async ({ page }) => {
    await setupAnalytics(page);

    const platformTable = page
      .locator(".platform-table")
      .first();

    await expect(platformTable).toContainText("FACEBOOK");
    await expect(platformTable).toContainText("415");
    await expect(platformTable).toContainText("531");
  });

  test("should display account performance data", async ({ page }) => {
    await setupAnalytics(page);

    const accountTable = page
      .locator(".platform-table")
      .nth(1);

    await expect(accountTable).toContainText("#9");
    await expect(accountTable).toContainText("FACEBOOK");
    await expect(accountTable).toContainText("415");
  });

  test("should display follower growth chart", async ({ page }) => {
    await setupAnalytics(page);

    await expect(
      page.locator(".growth-chart-card")
    ).toBeVisible();

    await expect(
      page.locator(".growth-chart-card .recharts-responsive-container")
    ).toBeVisible();

    await expect(
      page.locator(".growth-chart-card .recharts-line")
    ).toBeVisible();
  });

  test("should change follower growth date range", async ({ page }) => {
    await setupAnalytics(page);

    const rangeButtons = page.locator(
      ".growth-range-buttons button"
    );

    await expect(rangeButtons).toHaveCount(3);

    await rangeButtons.nth(0).click();
    await expect(rangeButtons.nth(0)).toHaveClass(/active/);

    await rangeButtons.nth(2).click();
    await expect(rangeButtons.nth(2)).toHaveClass(/active/);

    await rangeButtons.nth(1).click();
    await expect(rangeButtons.nth(1)).toHaveClass(/active/);
  });

  test("should display empty states when analytics data is unavailable", async ({
    page,
  }) => {
    await setupAnalytics(page, {
      dashboard: {
        accountPerformances: [],
      },
      platforms: [],
      history: [],
    });

    await expect(
      page.locator(".analytics-empty")
    ).toHaveCount(3);
  });


test("should refresh analytics data", async ({ page }) => {
  let dashboardRequests = 0;

  await setupAnalytics(page, {
    onDashboardRequest: () => {
      dashboardRequests++;
    },
  });

  await expect.poll(
    () => dashboardRequests
  ).toBeGreaterThan(0);

  const initialRequests = dashboardRequests;

  await page.locator(".refresh-button").click();

  await expect.poll(
    () => dashboardRequests
  ).toBe(initialRequests + 1);
});

  test("should display an error when analytics loading fails", async ({
    page,
  }) => {
    await setupAnalytics(page, {
      dashboardStatus: 500,
    });

    await expect(
      page.locator(".analytics-error[role='alert']")
    ).toBeVisible();
  });


test("should export analytics reports", async ({ page }) => {
  await setupAnalytics(page);

  const exportRequests = [];

  // Register after setupAnalytics so this handler takes priority.
  await page.route(
    "**/api/analytics/export/**",
    async (route) => {
      exportRequests.push(
        new URL(route.request().url()).pathname
      );

      await route.fulfill({
        status: 200,
        contentType: "application/octet-stream",
        body: "Playwright analytics export",
      });
    }
  );

  const exportButtons = page.locator(
    ".export-section button"
  );

  await expect(exportButtons).toHaveCount(3);

  const formats = ["csv", "excel", "pdf"];

  for (let i = 0; i < formats.length; i++) {
    const downloadPromise = page.waitForEvent("download");

    await exportButtons.nth(i).click();

    const download = await downloadPromise;

    await expect.poll(
      () => exportRequests.length
    ).toBe(i + 1);

    expect(exportRequests[i]).toContain(
      `/api/analytics/export/${formats[i]}`
    );

    expect(download.suggestedFilename()).toBe(
      `growfollowers-analytics.${
        formats[i] === "excel" ? "xlsx" : formats[i]
      }`
    );
  }

  expect(exportRequests).toHaveLength(3);
});

});
