
import { test, expect } from "@playwright/test";

async function loginAsUser(page) {
  await page.route("**/api/**", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify([]),
    });
  });

  await page.addInitScript(() => {
    localStorage.setItem("accessToken", "mock-user-token");
    localStorage.setItem(
      "user",
      JSON.stringify({
        userId: 1001,
        fullName: "Playwright User",
        email: "user@example.com",
        role: "USER",
      })
    );
  });

  await page.goto("/dashboard");

  await expect(page).toHaveURL(/\/dashboard$/);
}

test("should render dashboard layout and sidebar", async ({ page }) => {
  await loginAsUser(page);

  await expect(page.locator(".dashboard-sidebar")).toBeVisible();
  await expect(page.locator(".dashboard-brand")).toContainText("GrowFollowers");

  await expect(
    page.getByRole("navigation")
  ).toBeVisible();

  await expect(
    page.getByRole("button", { name: "logout" })
  ).toBeVisible();
});

test("should navigate to Analytics", async ({ page }) => {
  await loginAsUser(page);

  await page.locator('nav a[href="/analytics"]').click();

  await expect(page).toHaveURL(/\/analytics$/);
});

test("should navigate to Growth Goals", async ({ page }) => {
  await loginAsUser(page);

  await page.locator('nav a[href="/goals"]').click();

  await expect(page).toHaveURL(/\/goals$/);
});

test("should navigate to Social Accounts", async ({ page }) => {
  await loginAsUser(page);

  await page.locator('nav a[href="/social-accounts"]').click();

  await expect(page).toHaveURL(/\/social-accounts$/);
});

test("should navigate to Settings", async ({ page }) => {
  await loginAsUser(page);

  await page.locator('nav a[href="/settings"]').click();

  await expect(page).toHaveURL(/\/settings$/);
});

test("should log out and clear authentication", async ({ page }) => {
  await loginAsUser(page);

  await page.getByRole("button", { name: "logout" }).click();

  await expect(page).toHaveURL("/");

  expect(
    await page.evaluate(() => localStorage.getItem("accessToken"))
  ).toBeNull();

  expect(
    await page.evaluate(() => localStorage.getItem("user"))
  ).toBeNull();
});
