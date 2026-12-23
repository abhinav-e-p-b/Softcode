import { ChevronDown, ChevronRight, Home, LogOut, Menu, X } from "lucide-react";
import { useState } from "react";
import type { ReactNode } from "react";
import { Link, NavLink, Outlet, useNavigate } from "react-router";
import { useAuth } from "../../hooks/useAuth";
import { useToast } from "../../hooks/useToast";
import { Badge, Button, SoftCodeLogo } from "../ui";
import { Footer } from "./Footer";
import { ThemeToggle } from "./ThemeToggle";

export interface NavItem {
    to: string;
    label: string;
    icon: ReactNode;
    end?: boolean;
}

export interface NavSection {
    title: string;
    items: NavItem[];
}

interface SidebarShellProps {
    roleLabel: string;
    roleTone: "info" | "warning";
    homeTo: string;
    sections: NavSection[];
}

export function SidebarShell({
    roleLabel,
    roleTone,
    homeTo,
    sections,
}: SidebarShellProps) {
    const navigate = useNavigate();
    const { user, logout } = useAuth();
    const { showToast } = useToast();

    const [drawerOpen, setDrawerOpen] = useState(false);
    const [collapsed, setCollapsed] = useState<Record<string, boolean>>({});

    const handleLogout = () => {
        logout();
        setDrawerOpen(false);
        showToast("You have been logged out.", "info");
        navigate("/");
    };

    const toggleSection = (title: string) => {
        setCollapsed((prev) => ({ ...prev, [title]: !prev[title] }));
    };

    const renderSections = (onNavigate?: () => void) => (
        <nav className="flex flex-col gap-4" aria-label={`${roleLabel} navigation`}>
            {sections.map((section) => {
                const isCollapsed = Boolean(collapsed[section.title]);
                return (
                    <div key={section.title} className="flex flex-col gap-1">
                        <button
                            type="button"
                            onClick={() => toggleSection(section.title)}
                            aria-expanded={!isCollapsed}
                            className="flex items-center justify-between px-2 py-1 text-left font-pixel text-xs font-bold uppercase tracking-wider text-muted hover:text-fg cursor-pointer"
                        >
                            <span>{section.title}</span>
                            {isCollapsed ? (
                                <ChevronRight className="h-3.5 w-3.5" aria-hidden="true" />
                            ) : (
                                <ChevronDown className="h-3.5 w-3.5" aria-hidden="true" />
                            )}
                        </button>
                        {!isCollapsed && (
                            <div className="flex flex-col gap-1">
                                {section.items.map((item) => (
                                    <NavLink
                                        key={item.to}
                                        to={item.to}
                                        end={item.end}
                                        onClick={onNavigate}
                                        className={({ isActive }) =>
                                            [
                                                "flex items-center gap-2.5 rounded-[3px] border-2 px-2.5 py-2 text-sm font-semibold transition-colors",
                                                isActive
                                                    ? "border-primary bg-primary/15 text-fg"
                                                    : "border-transparent text-muted hover:bg-surface-alt hover:text-fg",
                                            ].join(" ")
                                        }
                                    >
                                        <span className="shrink-0" aria-hidden="true">{item.icon}</span>
                                        <span>{item.label}</span>
                                    </NavLink>
                                ))}
                            </div>
                        )}
                    </div>
                );
            })}

            <div className="mt-2 flex flex-col gap-1 border-t-2 border-line-subtle pt-3">
                <Link
                    to="/"
                    onClick={onNavigate}
                    className="flex items-center gap-2.5 rounded-[3px] border-2 border-transparent px-2.5 py-2 text-sm font-semibold text-muted hover:bg-surface-alt hover:text-fg"
                >
                    <Home className="h-4 w-4 shrink-0" aria-hidden="true" />
                    <span>Home</span>
                </Link>
                {user && (
                    <button
                        type="button"
                        onClick={handleLogout}
                        className="flex items-center gap-2.5 rounded-[3px] border-2 border-transparent px-2.5 py-2 text-left text-sm font-semibold text-danger hover:bg-danger/10 cursor-pointer"
                    >
                        <LogOut className="h-4 w-4 shrink-0" aria-hidden="true" />
                        <span>Log out</span>
                    </button>
                )}
            </div>
        </nav>
    );

    return (
        <div className="flex min-h-screen flex-col bg-bg text-fg">
            {/* Top bar */}
            <header className="sticky top-0 z-40 flex h-16 items-center justify-between gap-3 border-b-2 border-line bg-surface px-4">
                <div className="flex items-center gap-3">
                    <button
                        type="button"
                        onClick={() => setDrawerOpen(true)}
                        aria-label="Open navigation drawer"
                        className="pixel-input p-1.5 text-fg hover:bg-surface-alt lg:hidden cursor-pointer"
                    >
                        <Menu className="h-5 w-5" />
                    </button>
                    <Link to={homeTo} className="shrink-0">
                        <SoftCodeLogo />
                    </Link>
                    <Badge tone={roleTone} className="hidden sm:inline-flex">
                        {roleLabel}
                    </Badge>
                </div>

                <div className="flex items-center gap-2">
                    {user && (
                        <span className="hidden text-xs font-semibold text-muted md:inline">
                            {user.name}
                        </span>
                    )}
                    <ThemeToggle />
                    {user && (
                        <Button
                            variant="ghost"
                            size="sm"
                            onClick={handleLogout}
                            className="hidden sm:inline-flex"
                        >
                            <LogOut className="h-4 w-4" aria-hidden="true" />
                            <span>Log out</span>
                        </Button>
                    )}
                </div>
            </header>

            <div className="flex flex-1">
                {/* Desktop sidebar */}
                <aside className="hidden w-64 shrink-0 border-r-2 border-line bg-surface p-4 lg:block">
                    {renderSections()}
                </aside>

                {/* Mobile slide-over drawer */}
                {drawerOpen && (
                    <div
                        className="fixed inset-0 z-50 flex bg-[#050818]/75 lg:hidden"
                        onClick={() => setDrawerOpen(false)}
                    >
                        <aside
                            className="flex h-full w-72 max-w-[85vw] flex-col border-r-2 border-line bg-surface p-4 overflow-y-auto"
                            onClick={(e) => e.stopPropagation()}
                        >
                            <div className="mb-4 flex items-center justify-between border-b-2 border-line-subtle pb-3">
                                <SoftCodeLogo />
                                <button
                                    type="button"
                                    onClick={() => setDrawerOpen(false)}
                                    aria-label="Close navigation drawer"
                                    className="pixel-input p-1 text-fg hover:bg-surface-alt cursor-pointer"
                                >
                                    <X className="h-4 w-4" />
                                </button>
                            </div>
                            {renderSections(() => setDrawerOpen(false))}
                        </aside>
                    </div>
                )}

                {/* Main content */}
                <main className="min-w-0 flex-1 px-4 py-6 sm:px-6 lg:px-8">
                    <div className="mx-auto max-w-6xl">
                        <Outlet />
                    </div>
                </main>
            </div>

            <Footer />
        </div>
    );
}