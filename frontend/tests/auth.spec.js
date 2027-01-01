
import { test, expect } from "@playwright/test";

test.beforeEach(async ({ page }) => {
  // Mock unrelated API calls so tests don't depend on the backend.
  await page.route("**/api/**", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify([]),
    });
  });

  await page.goto("/");
});

test("should display the GrowFollowers login page", async ({ page }) => {
  await expect(
    page.getByText("GrowFollowers").first()
  ).toBeVisible();

  await expect(
    page.getByRole("heading", { name: "Welcome back!" })
  ).toBeVisible();

  await expect(page.getByLabel("Email address")).toBeVisible();
  await expect(page.locator("#password")).toBeVisible();

  await expect(
    page.getByRole("button", { name: "Sign in" })
  ).toBeVisible();
});

test("should validate required login fields", async ({ page }) => {
  const email = page.getByLabel("Email address");
  const password = page.locator("#password");

  await expect(email).toHaveAttribute("required", "");
  await expect(password).toHaveAttribute("required", "");

  await page.getByRole("button", { name: "Sign in" }).click();

  expect(
    await email.evaluate((element) => element.validity.valueMissing)
  ).toBe(true);

  await expect(page).toHaveURL("/");
});

test("should toggle password visibility", async ({ page }) => {
  const password = page.locator("#password");

  await password.fill("TestPassword123");

  await expect(password).toHaveAttribute("type", "password");

  await page.getByRole("button", { name: "Show password" }).click();

  await expect(password).toHaveAttribute("type", "text");

  await page.getByRole("button", { name: "Hide password" }).click();

  await expect(password).toHaveAttribute("type", "password");
});

test("should display an error for invalid login", async ({ page }) => {
  await page.route("**/api/users/login", async (route) => {
    await route.fulfill({
      status: 401,
      contentType: "application/json",
      body: JSON.stringify({
        message: "Invalid email or password",
      }),
    });
  });

  await page.getByLabel("Email address").fill("wrong@example.com");
  await page.locator("#password").fill("WrongPassword123");

  await page.getByRole("button", { name: "Sign in" }).click();

  await expect(page.getByRole("status")).toContainText(
    "Invalid email or password"
  );

  await expect(page).toHaveURL("/");
});

test("should log in a USER and navigate to dashboard", async ({ page }) => {
  await page.route("**/api/users/login", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        userId: 1001,
        fullName: "Playwright User",
        email: "user@example.com",
        role: "USER",
        accessToken: "mock-user-access-token",
      }),
    });
  });

  await page.getByLabel("Email address").fill("user@example.com");
  await page.locator("#password").fill("TestPassword123");

  await page.getByRole("button", { name: "Sign in" }).click();

  await expect(page).toHaveURL(/\/dashboard$/);

  await expect(
    page.getByRole("heading", { name: "Dashboard" })
  ).toBeVisible();

  expect(
    await page.evaluate(() => localStorage.getItem("accessToken"))
  ).toBe("mock-user-access-token");
});

test("should log in an ADMIN and navigate to admin dashboard", async ({ page }) => {
  await page.route("**/api/users/login", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        userId: 1002,
        fullName: "Playwright Admin",
        email: "admin@example.com",
        role: "ADMIN",
        accessToken: "mock-admin-access-token",
      }),
    });
  });

  await page.getByLabel("Email address").fill("admin@example.com");
  await page.locator("#password").fill("TestPassword123");

  await page.getByRole("button", { name: "Sign in" }).click();

  await expect(page).toHaveURL(/\/admin$/);
});

test("should display the registration form", async ({ page }) => {
  await page.getByRole("button", { name: "Create account" }).click();

  await expect(
    page.getByRole("heading", { name: "Create your account" })
  ).toBeVisible();

  await expect(page.locator("#fullName")).toBeVisible();
  await expect(page.locator("#email")).toBeVisible();
  await expect(page.locator("#password")).toBeVisible();

  await expect(
    page.getByRole("button", { name: "Create account" })
  ).toBeVisible();

  await expect(page.getByText("Terms of Service")).toBeVisible();
});

test("should validate required registration fields", async ({ page }) => {
  await page.getByRole("button", { name: "Create account" }).click();

  const fullName = page.locator("#fullName");
  const email = page.locator("#email");
  const password = page.locator("#password");

  await expect(fullName).toHaveAttribute("required", "");
  await expect(email).toHaveAttribute("required", "");
  await expect(password).toHaveAttribute("required", "");

  await expect(fullName).toHaveAttribute("minlength", "3");
  await expect(password).toHaveAttribute("minlength", "8");

  await page.getByRole("button", { name: "Create account" }).click();

  expect(
    await fullName.evaluate((element) => element.validity.valueMissing)
  ).toBe(true);
});

test("should register a new user successfully", async ({ page }) => {
  let registrationPayload;

  await page.route("**/api/users/register", async (route) => {
    registrationPayload = route.request().postDataJSON();

    await route.fulfill({
      status: 201,
      contentType: "application/json",
      body: JSON.stringify({
        message: "User registered successfully",
      }),
    });
  });

  await page.getByRole("button", { name: "Create account" }).click();

  await page.locator("#fullName").fill("Playwright Test User");
  await page.locator("#email").fill("newuser@example.com");
  await page.locator("#password").fill("TestPassword123");

  await page.getByRole("button", { name: "Create account" }).click();

  await expect(page.getByRole("status")).toContainText(
    "Account created successfully! Please sign in."
  );

  await expect(
    page.getByRole("heading", { name: "Welcome back!" })
  ).toBeVisible();

  expect(registrationPayload).toMatchObject({
    fullName: "Playwright Test User",
    email: "newuser@example.com",
    password: "TestPassword123",
    acquisitionSource: "WEBSITE",
  });
});

test("should display an error for duplicate email registration", async ({ page }) => {
  await page.route("**/api/users/register", async (route) => {
    await route.fulfill({
      status: 409,
      contentType: "application/json",
      body: JSON.stringify({
        message: "Email already exists",
      }),
    });
  });

  await page.getByRole("button", { name: "Create account" }).click();

  await page.locator("#fullName").fill("Existing User");
  await page.locator("#email").fill("existing@example.com");
  await page.locator("#password").fill("TestPassword123");

  await page.getByRole("button", { name: "Create account" }).click();

  await expect(page.getByRole("status")).toContainText(
    "Email already exists"
  );

  await expect(
    page.getByRole("heading", { name: "Create your account" })
  ).toBeVisible();
});

test("should submit referral and campaign registration details", async ({ page }) => {
  let registrationPayload;

  await page.route("**/api/users/register", async (route) => {
    registrationPayload = route.request().postDataJSON();

    await route.fulfill({
      status: 201,
      contentType: "application/json",
      body: JSON.stringify({
        message: "User registered successfully",
      }),
    });
  });

  await page.goto("/?ref=ab12cd34&utm_source=playwright");

  await page.getByRole("button", { name: "Create account" }).click();

  await page.locator("#fullName").fill("Campaign Test User");
  await page.locator("#email").fill("campaign@example.com");
  await page.locator("#password").fill("TestPassword123");

  await page.getByRole("button", { name: "Create account" }).click();

  await expect(page.getByRole("status")).toContainText(
    "Account created successfully! Please sign in."
  );

  expect(registrationPayload).toMatchObject({
    fullName: "Campaign Test User",
    email: "campaign@example.com",
    acquisitionSource: "CAMPAIGN",
    referralCode: "AB12CD34",
  });
});
