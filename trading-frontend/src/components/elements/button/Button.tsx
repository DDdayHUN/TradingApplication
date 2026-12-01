import type {ComponentPropsWithoutRef, ReactElement} from "react";

type ButtonProps = ComponentPropsWithoutRef<"button">
export default function Button({
    type = "button",
    className = "",
    children,
    ...props
}: ButtonProps): ReactElement {
    return(
        <>
            <button
                type = {type}
                className = {`
                    px-4 py-2
                    rounded-md
                    cursor-pointer
                    transition-colors
                    disabled:opacity-50
                    [corner-shape:squircle]
                    disabled:cursor-not-allowed
                    ${className}
                `}
                {...props}
            >
                {children}
            </button>
        </>
    );
}