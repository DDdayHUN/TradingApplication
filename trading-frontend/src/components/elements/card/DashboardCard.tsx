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
            <div className = {`
                bg-surface
                rounded-2xl
                [corner-shape:squircle]
                p-6
                 ${props.className}`}
            >
                <p className="text-secondary text-sm font-medium">
                    {props.title}
                </p>

                <p className={`
                text-3xl font-semibold
                tracking-tight tabular-nums
                mt-3
                ${props.valueClassName}
            `}>
                    {props.value}
                </p>

                {props.description && (
                    <p className="text-muted text-xs mt-3">
                        {props.description}
                    </p>
                )}
            </div>
        </>
    );
}