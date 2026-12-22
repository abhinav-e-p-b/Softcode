import {
    Bell,
    BookOpen,
    Code2,
    Compass,
    FolderSearch,
    History,
    LayoutDashboard,
    Settings,
    User,
} from "lucide-react";
import { SidebarShell } from "./SidebarShell";
import type { NavSection } from "./SidebarShell";

const candidateSections: NavSection[] = [
    {
        title: "Workspace",
        items: [
            { to: "/dashboard", label: "Dashboard", icon: <LayoutDashboard className="h-4 w-4" />, end: true },
            { to: "/questions", label: "Challenges", icon: <Compass className="h-4 w-4" /> },
            { to: "/practice", label: "Practice", icon: <Code2 className="h-4 w-4" /> },
            { to: "/history", label: "History", icon: <History className="h-4 w-4" /> },
            { to: "/analyzer", label: "Project Analyzer", icon: <FolderSearch className="h-4 w-4" /> },
        ],
    },
    {
        title: "Resources",
        items: [
            { to: "/learn", label: "Learn", icon: <BookOpen className="h-4 w-4" /> },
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

export function CandidateLayout() {
    return (
        <SidebarShell
            roleLabel="Candidate"
            roleTone="info"
            homeTo="/dashboard"
            sections={candidateSections}
        />
    );
}