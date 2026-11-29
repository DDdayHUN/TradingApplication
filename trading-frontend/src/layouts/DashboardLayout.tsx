import type {ReactElement} from "react";
import {Outlet} from "react-router";

export default function DashboardLayout(): ReactElement {
    return (
        <div className="min-h-screen bg-gray-800 text-white p-8">
            <div className="max-w-7xl mx-auto space-y-8">
                <Outlet />
            </div>
        </div>
    );
}