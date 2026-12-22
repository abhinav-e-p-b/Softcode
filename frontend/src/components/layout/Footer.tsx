import { Link } from "react-router";

export function Footer() {
    return (
        <footer className="border-t-2 border-line bg-surface-alt/60 text-muted">
            <div className="mx-auto flex max-w-7xl flex-col gap-3 px-4 py-6 text-xs sm:flex-row sm:items-center sm:justify-between">
                <p>
                    SoftCode analyses Spring Boot code and configuration statically. It
                    does not run submitted code or claim live runtime performance.
                </p>
                <div className="flex flex-wrap items-center gap-4 font-semibold">
                    <Link to="/about" className="hover:text-fg">About</Link>
                    <Link to="/learn" className="hover:text-fg">Learn</Link>
                    <span className="text-line">|</span>
                    {/* Temporary preview links until login/role guards land (Day 3 & 6) */}
                    <Link to="/" className="hover:text-fg">Public</Link>
                    <Link to="/dashboard" className="hover:text-fg">Candidate</Link>
                    <Link to="/admin" className="hover:text-fg">Admin</Link>
                </div>
            </div>
        </footer>
    );
}