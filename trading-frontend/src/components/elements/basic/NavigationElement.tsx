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
            className="
                relative w-full h-10
                flex items-center
                justify-center
                hover:bg-gray-700
                rounded-md
                lg:pl-3
                border-l-2 border-transparent
                hover:border-[#12BC7D]
            "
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