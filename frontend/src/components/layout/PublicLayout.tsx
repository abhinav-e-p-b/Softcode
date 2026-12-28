import { Menu, X } from "lucide-react";
import { useState } from "react";
import { Link, NavLink, Outlet, useLocation } from "react-router";
import { useAuth } from "../../hooks/useAuth";
import { Button, SoftCodeLogo } from "../ui";
import { Footer } from "./Footer";
import { ThemeToggle } from "./ThemeToggle";

const publicLinks = [
    { to: "/learn", label: "Learn" },
    { to: "/practice", label: "Practice" },
    { to: "/about", label: "About" },
];

export function PublicLayout() {
    const { user } = useAuth();
    const { pathname } = useLocation();
    const [menuOpen, setMenuOpen] = useState(false);

    const dashboardTo = user?.role === "ADMIN" ? "/admin" : "/dashboard";
    const isLanding = pathname === "/";

    const linkClass = ({ isActive }: { isActive: boolean }) =>
        [
            "rounded-[3px] px-2.5 py-1.5 text-sm font-bold transition-colors",
            isActive ? "bg-surface-alt text-primary" : "text-fg hover:bg-surface-alt",
        ].join(" ");

    return (
        <div className="flex min-h-screen flex-col bg-bg text-fg">
            <header className="sticky top-0 z-40 border-b-2 border-line bg-surface">
                <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-4">
                    <Link to="/" className="shrink-0" onClick={() => setMenuOpen(false)}>
                        <SoftCodeLogo />
                    </Link>

                    {/* Desktop links */}
                    <nav className="hidden items-center gap-2 md:flex" aria-label="Main navigation">
                        {publicLinks.map((link) => (
                            <NavLink key={link.to} to={link.to} className={linkClass}>
                                {link.label}
                            </NavLink>
                        ))}
                    </nav>

                    {/* Right controls */}
                    <div className="flex items-center gap-2">
                        <ThemeToggle />
                        <div className="hidden items-center gap-2 md:flex">
                            {user ? (
                                <Link to={dashboardTo}>
                                    <Button variant="primary" size="sm">Dashboard</Button>
                                </Link>
                            ) : (
                                <>
                                    <Link to="/login">
                                        <Button variant="ghost" size="sm">Log in</Button>
                                    </Link>
                                    {!isLanding && (
                                        <Link to="/register">
                                            <Button variant="primary" size="sm">Get Started</Button>
                                        </Link>
                                    )}
                                </>
                            )}
                        </div>
                        <button
                            type="button"
                            onClick={() => setMenuOpen((prev) => !prev)}
                            aria-label={menuOpen ? "Close menu" : "Open menu"}
                            aria-expanded={menuOpen}
                            className="pixel-input p-1.5 text-fg hover:bg-surface-alt md:hidden cursor-pointer"
                        >
                            {menuOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
                        </button>
                    </div>
                </div>

                {/* Mobile slide-out drawer */}
                {menuOpen && (
                    <div className="border-t-2 border-line bg-surface px-4 py-4 md:hidden">
                        <nav className="flex flex-col gap-2" aria-label="Mobile navigation">
                            {publicLinks.map((link) => (
                                <NavLink
                                    key={link.to}
                                    to={link.to}
                                    className={linkClass}
                                    onClick={() => setMenuOpen(false)}
                                >
                                    {link.label}
                                </NavLink>
                            ))}
                            <div className="mt-2 flex flex-col gap-2 border-t-2 border-line-subtle pt-3">
                                {user ? (
                                    <Link to={dashboardTo} onClick={() => setMenuOpen(false)}>
                                        <Button variant="primary" size="sm" fullWidth>Dashboard</Button>
                                    </Link>
                                ) : (
                                    <>
                                        <Link to="/login" onClick={() => setMenuOpen(false)}>
                                            <Button variant="ghost" size="sm" fullWidth>Log in</Button>
                                        </Link>
                                        {!isLanding && (
                                            <Link to="/register" onClick={() => setMenuOpen(false)}>
                                                <Button variant="primary" size="sm" fullWidth>Get Started</Button>
                                            </Link>
                                        )}
                                    </>
                                )}
                            </div>
                        </nav>
                    </div>
                )}
            </header>

            <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-8">
                <Outlet />
            </main>

            <Footer />
        </div>
    );
}