import type { ReactElement } from "react";
import { Outlet } from "react-router";
import Sidebar from "../components/sidebar/Sidebar.tsx";

export default function DashboardLayout(): ReactElement {
    // ============================================================
    // Return
    // ============================================================

    return (
        <div className="
            flex h-dvh w-full
            overflow-hidden
            bg-dashboard text-primary
        ">

            <Sidebar />

            <main className="flex-1 min-w-0 overflow-y-auto">
                <div className="min-h-full flex flex-col">
                    <div className="
                       w-full min-h-full max-w-7xl mx-auto
                       flex flex-col gap-8
                       p-4 md:p-6 lg:p-8
                    ">
                        <Outlet />
                    </div>
                </div>
            </main>

        </div>
    );
}