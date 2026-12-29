import { ArrowLeft, Home, ShieldAlert } from "lucide-react";
import { Link, useLocation } from "react-router";
import { Badge, Button, Card } from "../components/ui";
import { useAuth } from "../hooks/useAuth";

export default function NotFoundPage() {
  const { user } = useAuth();
  const { pathname } = useLocation();
  const isAdminPath = pathname.startsWith("/admin");
  const isForbidden = isAdminPath && user?.role !== "ADMIN";

  return (
    <div className="mx-auto flex max-w-lg flex-col items-center py-12 text-center">
      <Card padding="lg" className="w-full">
        <div className="flex flex-col items-center gap-4">
          <Badge tone={isForbidden ? "danger" : "warning"}>
            {isForbidden ? "No permission" : "404"}
          </Badge>

          {isForbidden && (
            <ShieldAlert
              className="h-8 w-8 text-danger"
              aria-hidden="true"
            />
          )}

          <h1 className="font-pixel text-3xl font-bold text-fg sm:text-4xl">
            {isForbidden ? "Access restricted" : "Page not found"}
          </h1>

          <p className="text-sm text-muted">
            {isForbidden
              ? "You do not have permission to view admin pages with a candidate account."
              : "The address you opened does not exist or may have been moved."}
          </p>

          <div className="mt-2 flex flex-wrap justify-center gap-2">
            {user && (
              <Link to={user.role === "ADMIN" ? "/admin" : "/dashboard"}>
                <Button variant="primary" size="sm">
                  <ArrowLeft className="h-4 w-4" aria-hidden="true" />
                  <span>Go to dashboard</span>
                </Button>
              </Link>
            )}
            <Link to="/">
              <Button variant={user ? "ghost" : "primary"} size="sm">
                <Home className="h-4 w-4" aria-hidden="true" />
                <span>Go home</span>
              </Button>
            </Link>
          </div>
        </div>
      </Card>
    </div>
  );
}
