
import { test, expect } from "@playwright/test";

const account = {
  id: 9,
  platform: "FACEBOOK",
  username: "growfollowers",
  status: "CONNECTED",
};

const sampleGoal = {
  id: 101,
  socialAccountId: 9,
  title: "Reach 1000 followers",
  platform: "FACEBOOK",
  username: "growfollowers",
  currentFollowers: 415,
  targetFollowers: 1000,
  progressPercentage: 41.5,
  remainingFollowers: 585,
  targetDate: "2027-01-31",
  status: "ACTIVE",
};

async function setupGoals(page, goals = [sampleGoal]) {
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

  await page.route("**/api/goals", async (route) => {
    if (route.request().method() === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(goals),
      });
      return;
    }

    await route.continue();
  });

  await page.route("**/api/goals/**", async (route) => {
    await route.continue();
  });

  await page.route("**/api/social-accounts", async (route) => {
    if (route.request().method() === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify([account]),
      });
      return;
    }

    await route.continue();
  });

  await page.goto("/goals");
}

test.describe("Growth Goals", () => {
  test("should display existing goals", async ({ page }) => {
    await setupGoals(page);

    await expect(
      page.getByRole("heading", { name: sampleGoal.title })
    ).toBeVisible();

    await expect(page.locator(".goal-card")).toHaveCount(1);
    await expect(page.locator(".goals-count")).toHaveText("1");
  });

  test("should display empty state when no goals exist", async ({
    page,
  }) => {
    await setupGoals(page, []);

    await expect(page.locator(".goal-card")).toHaveCount(0);
    await expect(page.locator(".goals-empty-state")).toBeVisible();
    await expect(page.locator(".goals-count")).toHaveText("0");
  });

  test("should display the goal creation form for connected accounts", async ({
    page,
  }) => {
    await setupGoals(page, []);

    await expect(page.locator("#goal-account")).toBeVisible();
    await expect(page.locator("#goal-title")).toBeVisible();
    await expect(page.locator("#goal-target")).toBeVisible();
    await expect(page.locator("#goal-date")).toBeVisible();

    await expect(
      page.locator("#goal-account option").filter({
        hasText: "FACEBOOK",
      })
    ).toHaveCount(1);
  });

  test("should create a new growth goal", async ({ page }) => {
    await setupGoals(page, []);

    let submittedGoal;

    await page.route("**/api/goals", async (route) => {
      if (route.request().method() === "POST") {
        submittedGoal = route.request().postDataJSON();

        await route.fulfill({
          status: 201,
          contentType: "application/json",
          body: JSON.stringify({
            id: 102,
            ...submittedGoal,
          }),
        });
        return;
      }

      if (route.request().method() === "GET") {
        await route.fulfill({
          status: 200,
          contentType: "application/json",
          body: JSON.stringify([]),
        });
        return;
      }

      await route.continue();
    });

    await page.locator("#goal-account").selectOption("9");
    await page.locator("#goal-title").fill("Reach 2000 followers");
    await page.locator("#goal-target").fill("2000");
    await page.locator("#goal-date").fill("2027-01-31");

    await page.locator('button[type="submit"]').click();

    await expect.poll(() => submittedGoal).toBeTruthy();

    expect(submittedGoal).toMatchObject({
      socialAccountId: 9,
      title: "Reach 2000 followers",
      targetFollowers: 2000,
      targetDate: "2027-01-31",
    });
  });

  test("should edit an existing growth goal", async ({ page }) => {
    await setupGoals(page);

    let updatedGoal;

    await page.route("**/api/goals/101", async (route) => {
      if (route.request().method() === "PUT") {
        updatedGoal = route.request().postDataJSON();

        await route.fulfill({
          status: 200,
          contentType: "application/json",
          body: JSON.stringify({
            id: 101,
            ...updatedGoal,
          }),
        });
        return;
      }

      await route.continue();
    });

    await page.locator(".goal-edit").click();

    await expect(page.locator("#goal-title")).toHaveValue(
      sampleGoal.title
    );

    await page.locator("#goal-title").fill("Reach 1500 followers");
    await page.locator("#goal-target").fill("1500");

    await page.locator('button[type="submit"]').click();

    await expect.poll(() => updatedGoal).toBeTruthy();

    expect(updatedGoal).toMatchObject({
      title: "Reach 1500 followers",
      targetFollowers: 1500,
      socialAccountId: 9,
    });
  });

  test("should cancel editing an existing goal", async ({ page }) => {
    await setupGoals(page);

    await page.locator(".goal-edit").click();

    await expect(page.locator("#goal-title")).toHaveValue(
      sampleGoal.title
    );

    await page.locator(".goals-cancel").click();

    await expect(page.locator("#goal-title")).toHaveValue("");
    await expect(page.locator("#goal-target")).toHaveValue("");
    await expect(page.locator(".goals-cancel")).toHaveCount(0);
  });

  test("should delete a goal after confirmation", async ({ page }) => {
    await setupGoals(page);

    let deleted = false;

    await page.route("**/api/goals/101", async (route) => {
      if (route.request().method() === "DELETE") {
        deleted = true;

        await route.fulfill({
          status: 204,
          body: "",
        });
        return;
      }

      await route.continue();
    });

    page.on("dialog", (dialog) => dialog.accept());

    await page.locator(".goal-delete").click();

    await expect.poll(() => deleted).toBe(true);
    await expect(page.locator(".goal-card")).toHaveCount(0);
  });

  test("should not delete a goal when confirmation is cancelled", async ({
    page,
  }) => {
    await setupGoals(page);

    let deleted = false;

    await page.route("**/api/goals/101", async (route) => {
      if (route.request().method() === "DELETE") {
        deleted = true;
        await route.fulfill({ status: 204, body: "" });
        return;
      }

      await route.continue();
    });

    page.on("dialog", (dialog) => dialog.dismiss());

    await page.locator(".goal-delete").click();

    await expect(page.locator(".goal-card")).toHaveCount(1);
    expect(deleted).toBe(false);
  });
});
