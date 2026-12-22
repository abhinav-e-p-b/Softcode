import {
    BarChart3,
    Bell,
    BookMarked,
    FileCode2,
    Inbox,
    LayoutDashboard,
    Settings,
    ShieldCheck,
    User,
    Users,
} from "lucide-react";
import { SidebarShell } from "./SidebarShell";
import type { NavSection } from "./SidebarShell";

const adminSections: NavSection[] = [
    {
        title: "Overview",
        items: [
            { to: "/admin", label: "Admin Dashboard", icon: <LayoutDashboard className="h-4 w-4" />, end: true },
            { to: "/admin/analytics", label: "Analytics", icon: <BarChart3 className="h-4 w-4" /> },
        ],
    },
    {
        title: "Content",
        items: [
            { to: "/admin/questions", label: "Questions", icon: <FileCode2 className="h-4 w-4" /> },
            { to: "/admin/knowledge", label: "Knowledge Base", icon: <BookMarked className="h-4 w-4" /> },
            { to: "/admin/rules", label: "Rules", icon: <ShieldCheck className="h-4 w-4" /> },
        ],
    },
    {
        title: "Platform",
        items: [
            { to: "/admin/submissions", label: "Submissions", icon: <Inbox className="h-4 w-4" /> },
            { to: "/admin/users", label: "Users", icon: <Users className="h-4 w-4" /> },
        ],
    },
    {
        title: "Account",
        items: [
            { to: "/notifications", label: "Notifications", icon: <Bell className="h-4 w-4" /> },
            { to: "/profile", label: "Profile", icon: <User className="h-4 w-4" /> },
            { to: "/settings", label: "Settings", icon: <Settings className="h-4 w-4" /> },
        ],
    },
];

export function AdminLayout() {
    return (
        <SidebarShell
            roleLabel="Admin"
            roleTone="warning"
            homeTo="/admin"
            sections={adminSections}
        />
    );
}