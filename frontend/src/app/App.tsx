import { Component, useEffect, useLayoutEffect, useState } from 'react';
import type { ReactNode } from 'react';
import {
  Link,
  Navigate,
  Outlet,
  Route,
  Routes,
  useLocation,
} from 'react-router';
import { useMutation } from '@tanstack/react-query';
import { LoginPage, PasswordPage } from '../features/authentication/AuthPages';
import { useSession } from '../features/authentication/session';
import { DocumentDetailPage } from '../features/documents/DocumentDetailPage';
import { DocumentsListPage } from '../features/documents/DocumentsListPage';
import { DocumentUploadPage } from '../features/documents/DocumentUploadPage';
import styles from './App.module.css';

const themes = ['Parchment', 'Graphite'] as const;
type Theme = (typeof themes)[number];
const themeKey = 'docflow-theme';

function readTheme(): Theme {
  try {
    if (localStorage.getItem(themeKey) === 'Graphite') return 'Graphite';
  } catch {
    // The theme can still be switched when browser storage is unavailable.
  }
  return 'Parchment';
}

function ThemeToggle() {
  const [theme, setTheme] = useState(readTheme);

  useLayoutEffect(() => {
    const root = document.documentElement;
    root.dataset.theme = theme.toLowerCase();
    document
      .querySelector('meta[name="theme-color"]')
      ?.setAttribute('content', getComputedStyle(root).backgroundColor);
  }, [theme]);

  function chooseTheme(choice: Theme) {
    setTheme(choice);
    try {
      localStorage.setItem(themeKey, choice);
    } catch {
      // The selection still applies for this visit.
    }
  }

  return (
    <div className={styles.themeToggle} role="group" aria-label="Theme">
      {themes.map((choice) => (
        <button
          type="button"
          key={choice}
          aria-label={choice === 'Parchment' ? 'Light theme' : 'Dark theme'}
          aria-pressed={theme === choice}
          onClick={() => chooseTheme(choice)}
        >
          <svg
            width="20"
            height="20"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            aria-hidden="true"
          >
            {choice === 'Parchment' ? (
              <>
                <circle cx="12" cy="12" r="4" />
                <path d="M12 2v2m0 16v2M2 12h2m16 0h2M4.93 4.93l1.42 1.42m11.3 11.3 1.42 1.42m0-14.14-1.42 1.42m-11.3 11.3-1.42 1.42" />
              </>
            ) : (
              <path d="M21 13.35A9 9 0 0 1 10.65 3 9 9 0 1 0 21 13.35Z" />
            )}
          </svg>
        </button>
      ))}
    </div>
  );
}

function ProtectedRoutes() {
  const session = useSession();
  const location = useLocation();
  if (!session.authenticated) return <Navigate to="/login" replace />;
  if (session.accountError)
    return (
      <section className={styles.intro}>
        <h1 tabIndex={-1}>Your account could not be loaded.</h1>
        <p role="alert">Check your connection and try again.</p>
        <button onClick={session.retryAccount}>Try again</button>
      </section>
    );
  if (session.accountPending)
    return <p role="status">Checking your account...</p>;
  if (session.user?.mustChangePassword && location.pathname !== '/password')
    return <Navigate to="/password" replace />;
  return <Outlet />;
}

export function App() {
  const session = useSession();
  const location = useLocation();
  const logout = useMutation({ mutationFn: session.logout });
  useEffect(() => {
    document.querySelector<HTMLElement>('h1')?.focus();
    document.title = 'DocFlow';
  }, [location.pathname]);

  return (
    <main className={styles.workspace}>
      <header className={styles.header}>
        <span className={styles.wordmark}>
          DocFlow<span aria-hidden="true">.</span>
        </span>
        {session.authenticated && session.user ? (
          <nav className={styles.navigation} aria-label="Account">
            <span>{session.user.username}</span>
            {!session.user.mustChangePassword && (
              <>
                <Link to="/documents">Documents</Link>
                <Link to="/password">Change password</Link>
              </>
            )}
            <button type="button" onClick={() => logout.mutate()}>
              Sign out
            </button>
          </nav>
        ) : (
          <span className={styles.caption}>Document workspace</span>
        )}
        <ThemeToggle />
      </header>
      <Routes>
        <Route
          path="/login"
          element={
            session.authenticated ? (
              <Navigate
                to={
                  session.user?.mustChangePassword ? '/password' : '/documents'
                }
                replace
              />
            ) : (
              <LoginPage />
            )
          }
        />
        <Route element={<ProtectedRoutes />}>
          <Route path="/password" element={<PasswordPage />} />
          <Route path="/documents" element={<DocumentsListPage />} />
          <Route path="/documents/new" element={<DocumentUploadPage />} />
          <Route path="/documents/:id" element={<DocumentDetailPage />} />
        </Route>
        <Route path="*" element={<Navigate to="/documents" replace />} />
      </Routes>
    </main>
  );
}

export class AppErrorBoundary extends Component<
  { children: ReactNode },
  { failed: boolean }
> {
  state = { failed: false };

  static getDerivedStateFromError() {
    return { failed: true };
  }

  render() {
    if (this.state.failed) {
      return (
        <main className={styles.workspace} role="alert">
          <h1>DocFlow could not open.</h1>
          <p>Reload the page to try again.</p>
          <a href="/">Reload DocFlow</a>
        </main>
      );
    }
    return this.props.children;
  }
}
