import type { ReactElement } from "react";

export default function ErrorPage(): ReactElement {
    return (
        <div className="flex flex-col gap-4 items-center justify-center min-h-screen bg-dashboard">
            <h1 className="text-5xl font-bold text-red-600">
                500
            </h1>
            <p className ="text-4xl font-bold text-red-500">Connection Error</p>
            <button
                onClick={() => {
                    window.location.replace("/");
                }}
                className = "font-bold text-3xl rounded-xl p-3 hover:cursor-pointer"
            >
            retry
            </button>
        </div>
    );
}