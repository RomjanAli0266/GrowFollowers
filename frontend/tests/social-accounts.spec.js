
import { test, expect } from "@playwright/test";

const initialAccounts = [
  {
    id: 9,
    platform: "FACEBOOK",
    username: "growfollowers",
    displayName: "GrowFollowers",
    profileUrl: "https://facebook.com/growfollowers",
    status: "CONNECTED",
  },
  {
    id: 10,
    platform: "INSTAGRAM",
    username: "creator_test",
    displayName: "Creator Test",
    profileUrl: "https://instagram.com/creator_test",
    status: "CONNECTED",
  },
];

const facebookPages = [
  {
    pageId: "123456789",
    pageName: "GrowFollowers Page",
  },
  {
    pageId: "987654321",
    pageName: "Creator Page",
  },
];

async function setupSocialAccounts(page, options = {}) {
  const {
    accounts = initialAccounts,
    pendingPages = [],
    accountsStatus = 200,
    saveStatus = 200,
    disconnectStatus = 204,
  } = options;

  const requests = {
    create: [],
    update: [],
    disconnect: [],
    selectPage: [],
    refresh: 0,
  };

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
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname;
    const method = request.method();

    if (path === "/api/social-accounts" && method === "GET") {
      requests.refresh++;

      await route.fulfill({
        status: accountsStatus,
        contentType: "application/json",
        body: JSON.stringify(accounts),
      });
      return;
    }

    if (path === "/api/social-accounts" && method === "POST") {
      requests.create.push(request.postDataJSON());

      await route.fulfill({
        status: saveStatus,
        contentType: "application/json",
        body: JSON.stringify({
          id: 11,
          ...request.postDataJSON(),
          status: "CONNECTED",
        }),
      });
      return;
    }

    if (
      path.startsWith("/api/social-accounts/") &&
      method === "PUT"
    ) {
      requests.update.push({
        path,
        body: request.postDataJSON(),
      });

      await route.fulfill({
        status: saveStatus,
        contentType: "application/json",
        body: JSON.stringify({
          id: 9,
          ...request.postDataJSON(),
          status: "CONNECTED",
        }),
      });
      return;
    }

    if (
      path.startsWith("/api/social-accounts/") &&
      method === "DELETE"
    ) {
      requests.disconnect.push(path);

      await route.fulfill({
        status: disconnectStatus,
      });
      return;
    }

    if (
      path === "/api/social-accounts/facebook/pending-pages"
    ) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(pendingPages),
      });
      return;
    }

    if (
      path === "/api/social-accounts/instagram/oauth-profile/10"
    ) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          id: "instagram-profile-10",
          username: "creator_test",
        }),
      });
      return;
    }

    if (
      path === "/api/social-accounts/facebook/select-page" &&
      method === "POST"
    ) {
      requests.selectPage.push(request.postDataJSON());

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({ success: true }),
      });
      return;
    }

    if (
      path === "/api/social-accounts/instagram/connect" ||
      path === "/api/social-accounts/facebook/connect"
    ) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          authorizationUrl: "https://example.com/oauth",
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

  await page.goto("/social-accounts");

  return requests;
}

test.describe("Social Accounts", () => {
  test("should display connected social accounts", async ({ page }) => {
    await setupSocialAccounts(page);

    await expect(
      page.locator(".social-header h1")
    ).toBeVisible();

    await expect(
      page.locator(".social-account-card")
    ).toHaveCount(2);

    await expect(
      page.locator(".social-account-card").filter({
        hasText: "GrowFollowers",
      })
    ).toContainText("Connected");
  });

  test("should display empty state when no accounts exist", async ({
    page,
  }) => {
    await setupSocialAccounts(page, {
      accounts: [],
    });

    await expect(
      page.locator(".social-empty")
    ).toBeVisible();
  });

  test("should open and cancel the new account form", async ({
    page,
  }) => {
    await setupSocialAccounts(page);

    await page
      .getByRole("button", { name: /connect account/i })
      .click();

    await expect(
      page.locator(".social-form-card form")
    ).toBeVisible();

    await page.getByLabel("Username").fill("new_creator");

    await page
      .getByRole("button", { name: /cancel/i })
      .click();

    await expect(
      page.locator(".social-form-card form")
    ).toHaveCount(0);
  });

  test("should connect a new social account", async ({ page }) => {
    const requests = await setupSocialAccounts(page);

    await page
      .getByRole("button", { name: /connect account/i })
      .click();

    await page.getByLabel("Username").fill("new_creator");
    await page.getByLabel("Display name").fill("New Creator");
    await page
      .getByLabel("Profile URL")
      .fill("https://instagram.com/new_creator");

    await page
      .locator(".social-form-card form")
      .getByRole("button", { name: /^connect$/i })
      .click();

    await expect.poll(
      () => requests.create.length
    ).toBe(1);

    expect(requests.create[0]).toMatchObject({
      platform: "INSTAGRAM",
      username: "new_creator",
      displayName: "New Creator",
      profileUrl: "https://instagram.com/new_creator",
    });

    await expect(
      page.getByRole("status").filter({
        hasText: /connected successfully/i,
      })
    ).toBeVisible();
  });

  test("should edit an existing social account", async ({ page }) => {
    const requests = await setupSocialAccounts(page);

    const accountCard = page
      .locator(".social-account-card")
      .filter({ hasText: "GrowFollowers" });

    await accountCard
      .getByRole("button", { name: /edit/i })
      .click();

    await expect(
      page.locator(".social-form-card form")
    ).toBeVisible();

    await expect(
      page.getByLabel("Username")
    ).toHaveValue("growfollowers");

    await page.getByLabel("Username").fill("updated_creator");

    await page
      .locator(".social-form-card form")
      .getByRole("button", { name: /update account/i })
      .click();

    await expect.poll(
      () => requests.update.length
    ).toBe(1);

    expect(requests.update[0].path).toBe(
      "/api/social-accounts/9"
    );

    expect(requests.update[0].body.username).toBe(
      "updated_creator"
    );
  });

  test("should cancel account disconnection", async ({ page }) => {
    const requests = await setupSocialAccounts(page);

    page.on("dialog", (dialog) => dialog.dismiss());

    const accountCard = page
      .locator(".social-account-card")
      .filter({ hasText: "GrowFollowers" });

    await accountCard
      .getByRole("button", { name: /disconnect/i })
      .click();

    expect(requests.disconnect).toHaveLength(0);

    await expect(accountCard).toBeVisible();
  });

  test("should disconnect an account after confirmation", async ({
    page,
  }) => {
    const requests = await setupSocialAccounts(page);

    page.on("dialog", (dialog) => dialog.accept());

    const accountCard = page
      .locator(".social-account-card")
      .filter({ hasText: "GrowFollowers" });

    await accountCard
      .getByRole("button", { name: /disconnect/i })
      .click();

    await expect.poll(
      () => requests.disconnect.length
    ).toBe(1);

    expect(requests.disconnect[0]).toBe(
      "/api/social-accounts/9"
    );

    await expect(
      page.getByRole("status").filter({
        hasText: /disconnected successfully/i,
      })
    ).toBeVisible();
  });

  test("should display Facebook Page selection", async ({ page }) => {
    await setupSocialAccounts(page, {
      pendingPages: facebookPages,
    });

    await expect(
      page.locator(".facebook-page-selection")
    ).toBeVisible();

    await expect(
      page.locator("#facebookPage")
    ).toHaveValue("123456789");

    await expect(
      page.locator("#facebookPage option")
    ).toHaveCount(2);
  });

  test("should connect the selected Facebook Page", async ({
    page,
  }) => {
    const requests = await setupSocialAccounts(page, {
      pendingPages: facebookPages,
    });

    await page.locator("#facebookPage").selectOption("987654321");

    await page
      .locator(".facebook-page-selection")
      .getByRole("button", { name: /connect selected page/i })
      .click();

    await expect.poll(
      () => requests.selectPage.length
    ).toBe(1);

    expect(requests.selectPage[0]).toEqual({
      pageId: "987654321",
    });
  });

  test("should display an error when account loading fails", async ({
    page,
  }) => {
    await setupSocialAccounts(page, {
      accountsStatus: 500,
    });

    await expect(
      page.getByRole("alert")
    ).toBeVisible();
  });

  test("should refresh connected accounts", async ({ page }) => {
    const requests = await setupSocialAccounts(page);

    await expect.poll(
      () => requests.refresh
    ).toBe(1);

    const refreshButton = page
      .locator(".social-accounts-section")
      .getByRole("button", { name: /refresh/i });

    await refreshButton.click();

    await expect.poll(
      () => requests.refresh
    ).toBe(2);
  });
});
