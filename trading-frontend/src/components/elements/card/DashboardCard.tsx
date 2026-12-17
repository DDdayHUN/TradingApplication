import type {ReactElement, ReactNode} from "react";

interface DashboardCardProps {
    title: string;
    value: ReactNode;
    description?: string;
    className?: string;
    valueClassName?: string;
}

export default function DashboardCard(props: DashboardCardProps): ReactElement {
    return (
        <>
            <div
                className={`min-w-0 rounded-2xl bg-surface p-4 sm:p-6
                 [corner-shape:squircle] @container ${props.className ?? ""}`}
            >
                <p className="text-sm font-medium text-secondary">{props.title}</p>

                <div
                    className={`mt-3 text-[clamp(1.25rem,calc(0.5rem+5cqi),2.5rem)]
                     font-semibold tracking-tight tabular-nums wrap-anywhere 
                     ${props.valueClassName ?? ""}`}
                >
                    {props.value === "" ? "-" : props.value ?? "-"}
                </div>

                {props.description && (
                    <p className="mt-3 text-xs text-muted">
                        {props.description}
                    </p>
                )}
            </div>
        </>
    );
}