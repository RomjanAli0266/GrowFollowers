
import { test, expect } from "@playwright/test";

const mockNotifications = [
  {
    id: 101,
    title: "Goal Completed!",
    message: "Your goal has been completed.",
    read: false,
    createdAt: "2026-12-30T10:00:00",
  },
  {
    id: 102,
    title: "Follower Milestone",
    message: "You reached 500 followers.",
    read: false,
    createdAt: "2026-12-30T11:00:00",
  },
  {
    id: 103,
    title: "Previous Update",
    message: "Your analytics were updated.",
    read: true,
    createdAt: "2026-12-29T10:00:00",
  },
];

async function setupNotifications(page, enabled = true) {
  await page.route("**/api/**", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify([]),
    });
  });

  await page.route("**/api/notifications/preferences", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        notificationsEnabled: enabled,
        goalCompletionEnabled: true,
      }),
    });
  });

  await page.route("**/api/notifications", async (route) => {
    if (route.request().method() === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(mockNotifications),
      });
      return;
    }

    await route.continue();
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
}

test("should open and close notification dropdown", async ({ page }) => {
  await setupNotifications(page);

  const bell = page.getByRole("button", {
    name: "Notifications, 2 unread",
  });

  await expect(bell).toBeVisible();
  await bell.click();

  await expect(
    page.getByRole("heading", { name: "Notifications" })
  ).toBeVisible();

  await expect(
    page.getByText("2 unread")
  ).toBeVisible();

  await page.getByRole("button", {
    name: "Close notifications",
  }).click();

  await expect(
    page.locator(".notification-dropdown")
  ).toHaveCount(0);
});

test("should display the unread notification count", async ({ page }) => {
  await setupNotifications(page);

  await expect(
    page.locator(".notification-count")
  ).toHaveText("2");
});

test("should filter notifications by All, Unread and Read", async ({ page }) => {
  await setupNotifications(page);

  await page.getByRole("button", {
    name: "Notifications, 2 unread",
  }).click();

  const notificationItems = page.locator(".notification-item");

  await expect(notificationItems).toHaveCount(3);

  await page.getByRole("button", { name: "Unread", exact: true }).click();

  await expect(notificationItems).toHaveCount(2);

  await expect(
    page.getByText("Previous Update")
  ).toHaveCount(0);

  await page.getByRole("button", { name: "Read", exact: true }).click();

  await expect(notificationItems).toHaveCount(1);

  await expect(
    page.getByText("Previous Update")
  ).toBeVisible();

  await page.getByRole("button", { name: "All", exact: true }).click();

  await expect(notificationItems).toHaveCount(3);
});

test("should mark one notification as read", async ({ page }) => {
  await setupNotifications(page);

  await page.route("**/api/notifications/101/read", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        ...mockNotifications[0],
        read: true,
      }),
    });
  });

  await page.getByRole("button", {
    name: "Notifications, 2 unread",
  }).click();

  const firstNotification = page
    .locator(".notification-item")
    .filter({ hasText: "Goal Completed!" });

  await firstNotification.getByRole("button", {
    name: "Mark as read",
  }).click();

  await expect(firstNotification).toHaveClass(/read/);

  await expect(
    page.locator(".notification-count")
  ).toHaveText("1");
});

test("should mark all notifications as read", async ({ page }) => {
  await setupNotifications(page);

  await page.route("**/api/notifications/read-all", async (route) => {
    await route.fulfill({
      status: 204,
      body: "",
    });
  });

  await page.getByRole("button", {
    name: "Notifications, 2 unread",
  }).click();

  await page.getByRole("button", {
    name: "Mark all as read",
  }).click();

  await expect(
    page.locator(".notification-count")
  ).toHaveCount(0);

  await expect(
    page.locator(".notification-item.unread")
  ).toHaveCount(0);

  await expect(
    page.locator(".notification-item.read")
  ).toHaveCount(3);
});

test("should delete a notification after confirmation", async ({ page }) => {
  await setupNotifications(page);

  await page.route("**/api/notifications/101", async (route) => {
    if (route.request().method() === "DELETE") {
      await route.fulfill({
        status: 204,
        body: "",
      });
      return;
    }

    await route.continue();
  });

  await page.getByRole("button", {
    name: "Notifications, 2 unread",
  }).click();

  page.once("dialog", async (dialog) => {
    expect(dialog.message()).toBe(
      "Are you sure you want to delete this notification?"
    );

    await dialog.accept();
  });

  const firstNotification = page
    .locator(".notification-item")
    .filter({ hasText: "Goal Completed!" });

  await firstNotification.getByRole("button", {
    name: "Delete notification",
  }).click();

  await expect(
    page.getByText("Goal Completed!")
  ).toHaveCount(0);

  await expect(
    page.locator(".notification-item")
  ).toHaveCount(2);
});

test("should hide notification bell when notifications are disabled", async ({ page }) => {
  await setupNotifications(page, false);

  await expect(
    page.locator(".notification-bell")
  ).toHaveCount(0);
});
