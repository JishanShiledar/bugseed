"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";

// Top navigation for logged-in pages.
const LINKS = [
  { href: "/assistant", label: "Assistant", testId: "nav-assistant" },
  { href: "/history", label: "History", testId: "nav-history" },
  { href: "/billing", label: "Billing", testId: "nav-billing" },
  { href: "/account", label: "Account", testId: "nav-account" },
  { href: "/lab", label: "Lab", testId: "nav-lab" },
];

export default function AppNav() {
  const pathname = usePathname(); // the current URL path, e.g. "/assistant"
  const router = useRouter();

  async function logout() {
    await fetch("/api/auth/logout", { method: "POST" });
    router.replace("/login");
  }

  return (
    <nav className="flex items-center gap-4 border-b border-zinc-200 bg-white px-6 py-3">
      <span className="font-semibold text-zinc-900">NoteMind</span>
      {LINKS.map((link) => (
        <Link
          key={link.href} // React needs a unique key for each item in a list
          href={link.href}
          data-testid={link.testId}
          aria-current={pathname === link.href ? "page" : undefined}
          className={pathname === link.href ? "font-medium text-zinc-900" : "text-zinc-600"}
        >
          {link.label}
        </Link>
      ))}
      <button
        type="button"
        onClick={logout}
        data-testid="logout-button"
        className="ml-auto rounded border border-zinc-300 px-3 py-1 text-sm text-zinc-900"
      >
        Log out
      </button>
    </nav>
  );
}
