import type {ReactElement} from "react";
import {NavLink} from "react-router";

interface NavigationElementProps{
    text: string,
    icon?: string,
    iconClassName?: string,
    to: string
}

export default function NavigationElement(props: NavigationElementProps): ReactElement {
    return (
        <NavLink
            to = {props.to}
            className = {({isActive}) => `
                flex items-center gap-3
                w-full h-11 px-3
                rounded-xl
                [corner-shape:squircle]
                transition-transform duration-150
                hover:scale-95
                active:scale-97
                ease-out
            
                ${isActive
                    ? "bg-surface-active text-primary"
                    : "text-secondary hover:bg-surface-hover"
                 }
            `}
        >
            {props.icon && (
                <img
                    src={props.icon}
                    alt="Navigation element icon"
                    className= {props.iconClassName}
                />
            )}

            <div className="w-full text-left pl-2 text-white text-[14px]">
                {props.text}
            </div>
        </NavLink>
    )
}