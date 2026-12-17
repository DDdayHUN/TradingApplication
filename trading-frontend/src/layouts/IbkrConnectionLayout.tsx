import type {ReactElement} from "react";
import useIbkrConnection from "../hooks/useIbkrConnection.ts";
import { Outlet } from "react-router";

export default function IbkrConnectionLayout(): ReactElement {
    // ============================================================
    // Field(s)
    // ============================================================

    const {connected, error} = useIbkrConnection();

    // ============================================================
    // Return
    // ============================================================

    if (!connected) {
        return (
            <div className="flex-1 flex flex-col items-center justify-center gap-4">
                <p className="text-red-500 text-3xl font-semibold">
                    {error?.status}
                </p>

                <p className="text-red-400 text-lg">
                    {error?.statusText}
                </p>
            </div>
        );
    }

    return <Outlet />
}