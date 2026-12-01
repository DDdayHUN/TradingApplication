import type {ReactElement} from "react";
import useIbkrConnection from "../hooks/useIbkrConnection.ts";
import { Outlet } from "react-router";

export default function IbkrConnectionLayout(): ReactElement {
    // ============================================================
    // Field(s)
    // ============================================================

    const {connected, connecting, error} = useIbkrConnection();

    // ============================================================
    // Return
    // ============================================================

    if (connecting) {
        return (
            <div className="flex-1 flex items-center justify-center">
                <p className="text-gray-400 text-lg animate-pulse">
                    Connecting to IBKR...
                </p>
            </div>
        );
    }

    if (!connected) {
        return (
            <div className="flex-1 flex flex-col items-center justify-center gap-4">
                <p className="text-red-500 text-3xl font-semibold">
                    {error}
                </p>

                <p className="text-red-400 text-lg">
                    Unable to connect to IBKR.
                </p>
            </div>
        );
    }

    return <Outlet />
}