
import { test, expect } from "@playwright/test";

test("unauthenticated user is redirected from dashboard to login", async ({ page }) => {
  await page.goto("/dashboard");

  await expect(page).toHaveURL("/");
  await expect(
    page.getByRole("heading", { name: "Welcome back!" })
  ).toBeVisible();
});

test("unauthenticated user is redirected from admin to login", async ({ page }) => {
  await page.goto("/admin");

  await expect(page).toHaveURL("/");
  await expect(
    page.getByRole("heading", { name: "Welcome back!" })
  ).toBeVisible();
});

test("USER cannot access admin dashboard", async ({ page }) => {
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

  await page.goto("/admin");

  await expect(page).toHaveURL(/\/dashboard$/);
});

test("ADMIN can access admin dashboard", async ({ page }) => {
  await page.route("**/api/**", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify([]),
    });
  });

  await page.addInitScript(() => {
    localStorage.setItem("accessToken", "mock-admin-token");
    localStorage.setItem(
      "user",
      JSON.stringify({
        userId: 1002,
        fullName: "Playwright Admin",
        email: "admin@example.com",
        role: "ADMIN",
      })
    );
  });

  await page.goto("/admin");

  await expect(page).toHaveURL(/\/admin$/);
});

test("authenticated USER can access dashboard", async ({ page }) => {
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
  await expect(
    page.getByRole("heading", { name: "Dashboard" })
  ).toBeVisible();
});
