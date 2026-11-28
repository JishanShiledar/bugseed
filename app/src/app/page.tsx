import Link from "next/link";

// Home page: a short intro and links to sign up or log in.
export default function Home() {
  return (
    <main className="flex flex-1 flex-col items-center justify-center gap-6 bg-zinc-50 p-6 text-center">
      <h1 className="text-4xl font-semibold text-zinc-900">NoteMind</h1>
      <p className="max-w-md text-lg text-zinc-600">
        Paste your meeting notes and get the action items: task, owner and due date.
      </p>
      <div className="flex gap-3">
        <Link
          href="/signup"
          data-testid="home-signup-link"
          className="rounded bg-zinc-900 px-5 py-2 font-medium text-white"
        >
          Sign up
        </Link>
        <Link
          href="/login"
          data-testid="home-login-link"
          className="rounded border border-zinc-300 px-5 py-2 font-medium text-zinc-900"
        >
          Log in
        </Link>
      </div>
    </main>
  );
}
