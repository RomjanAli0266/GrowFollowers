import { test, expect } from "@playwright/test";

const today = new Date();

const twoDaysAgo = new Date(today);
twoDaysAgo.setDate(today.getDate() - 2);

const yesterday = new Date(today);
yesterday.setDate(today.getDate() - 1);

const accounts = [
  {
    id: 9,
    platform: "FACEBOOK",
    username: "growfollowers",
    status: "CONNECTED",
  },
];

const analytics = {
  totalFollowers: 415,
};

const history = [
  {
    followers: 400,
    totalLikes: 8,
    totalEngagements: 10,
    totalViews: 180,
    totalReach: 80,
    recordedAt: twoDaysAgo.toISOString(),
  },
  {
    followers: 415,
    totalLikes: 11,
    totalEngagements: 13,
    totalViews: 230,
    totalReach: 95,
    recordedAt: yesterday.toISOString(),
  },
];

const growth = {
  startingFollowers: 400,
  endingFollowers: 415,
  followerIncrease: 15,
};

async function setupAudience(page, options = {}) {
  const {
    socialAccounts = accounts,
    dashboard = analytics,
    accountTrends = history,
    periodGrowth = growth,
    dashboardStatus = 200,
    accountsStatus = 200,
    trendsStatus = 200,
    growthStatus = 200,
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

  await page.route("**/api/**", async (route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;

    if (path === "/api/social-accounts") {
      await route.fulfill({
        status: accountsStatus,
        contentType: "application/json",
        body: JSON.stringify(socialAccounts),
      });
      return;
    }

    if (path === "/api/analytics/dashboard") {
      await route.fulfill({
        status: dashboardStatus,
        contentType: "application/json",
        body: JSON.stringify(dashboard),
      });
      return;
    }

    if (path.match(/^\/api\/analytics\/account\/\d+\/period-growth$/)) {
      await route.fulfill({
        status: growthStatus,
        contentType: "application/json",
        body: JSON.stringify(periodGrowth),
      });
      return;
    }

    if (path.match(/^\/api\/analytics\/account\/\d+\/trends$/)) {
      await route.fulfill({
        status: trendsStatus,
        contentType: "application/json",
        body: JSON.stringify({
          content: accountTrends,
          totalPages: 1,
          totalElements: accountTrends.length,
        }),
      });
      return;
    }

    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify([]),
    });
  });

  await page.goto("/audience");
}

test.describe("Audience", () => {
  test("should display audience page", async ({ page }) => {
    await setupAudience(page);

    await expect(page.locator(".audience-header h1")).toBeVisible();
    await expect(page.locator(".audience-content")).toBeVisible();
  });

  test("should display all seven audience cards", async ({ page }) => {
    await setupAudience(page);

    await expect(page.locator(".audience-card")).toHaveCount(7);

    await expect(page.locator(".audience-card").filter({
      hasText: "415",
    }).first()).toBeVisible();
  });

  test("should calculate new followers and growth percentage", async ({
    page,
  }) => {
    await setupAudience(page);

    const cards = page.locator(".audience-stats").first()
      .locator(".audience-card");

    await expect(cards).toHaveCount(3);
    await expect(cards.nth(1).locator("h2")).toHaveText("15");
    await expect(cards.nth(2).locator("h2")).toHaveText("+3.75%");
  });

  test("should display engagement insights", async ({ page }) => {
    await setupAudience(page);

    const cards = page.locator(".engagement-stats .audience-card");

    await expect(cards).toHaveCount(4);
    await expect(cards.nth(0).locator("h2")).toHaveText("11");
    await expect(cards.nth(1).locator("h2")).toHaveText("13");
    await expect(cards.nth(2).locator("h2")).toHaveText("230");
    await expect(cards.nth(3).locator("h2")).toHaveText("13.68%");
  });

  test("should show N/A when reach is unavailable", async ({ page }) => {
    const noReachHistory = history.map((snapshot) => ({
      ...snapshot,
      totalReach: null,
    }));

    await setupAudience(page, {
      accountTrends: noReachHistory,
    });

    await expect(
      page.locator(".engagement-stats .audience-card").nth(3).locator("h2")
    ).toHaveText("N/A");
  });

  test("should show N/A when no connected accounts exist", async ({
    page,
  }) => {
    await setupAudience(page, {
      socialAccounts: [
        {
          id: 9,
          platform: "FACEBOOK",
          username: "growfollowers",
          status: "DISCONNECTED",
        },
      ],
    });

    await expect(page.locator(".audience-stats").first()
      .locator(".audience-card")).toHaveCount(3);

    await expect(
      page.locator(".engagement-stats .audience-card").nth(3).locator("h2")
    ).toHaveText("N/A");
  });

  test("should show N/A when follower history is insufficient", async ({
    page,
  }) => {
    await setupAudience(page, {
      periodGrowth: {
        startingFollowers: null,
        endingFollowers: null,
        followerIncrease: null,
      },
    });

    await expect(
      page.locator(".audience-stats").first()
        .locator(".audience-card").nth(1).locator("h2")
    ).toHaveText("N/A");
  });

  test("should display an error when analytics API fails", async ({
    page,
  }) => {
    await setupAudience(page, {
      dashboardStatus: 500,
    });

    await expect(page.getByRole("alert"))
      .toHaveText("Unable to load audience analytics.");
  });

  test("should display audience data when social accounts API fails", async ({
    page,
  }) => {
    await setupAudience(page, {
      accountsStatus: 500,
    });

    await expect(page.locator(".audience-stats").first()
      .locator(".audience-card").nth(0).locator("h2"))
      .toHaveText("415");

    await expect(page.getByText(
      "Unable to load connected social accounts."
    )).toBeVisible();
  });

  test("should change reporting period", async ({ page }) => {
    await setupAudience(page);

    const selector = page.locator("#audience-period");

    await expect(selector).toHaveValue("30");

    await selector.selectOption("7");
    await expect(selector).toHaveValue("7");
    await expect(page.locator(".audience-content"))
      .toContainText("last 7 days");

    await selector.selectOption("90");
    await expect(selector).toHaveValue("90");
    await expect(page.locator(".audience-content"))
      .toContainText("last 90 days");
  });

  test("should persist reporting period after refresh", async ({ page }) => {
    await setupAudience(page);

    await page.locator("#audience-period").selectOption("7");

    await expect.poll(async () =>
      page.evaluate(() =>
        localStorage.getItem("audienceReportingPeriod")
      )
    ).toBe("7");

    await page.reload();

    await expect(page.locator("#audience-period")).toHaveValue("7");
  });

  test("should display audience overview information", async ({
    page,
  }) => {
    await setupAudience(page);

    await expect(page.locator(".audience-demo"))
      .toHaveCount(0);

    await expect(page.locator(".audience-content h2"))
      .toHaveText("Follower Growth Trend");
  });
});
