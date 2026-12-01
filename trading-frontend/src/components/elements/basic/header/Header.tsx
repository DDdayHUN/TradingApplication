import type {ReactElement} from "react";

interface HeaderProps {
    title: string;
    className?: string;
}

export default function Header(props: HeaderProps): ReactElement {
    return (
        <>
            <div className = {`flex justify-between items-center ${props.className}`}>
                <div>
                    <h1 className="text-3xl font-bold">
                        {props.title}
                    </h1>
                </div>
            </div>
        </>
    )
}