import {type ReactElement, useEffect, useState} from "react";
import NavigationElement from "../elements/basic/NavigationElement.tsx";
import logo from "../../../public/logo.png"
import portfolioIcon from "../../assets/icons/portfolio.svg"
import statisticsIcon from "../../assets/icons/statistics.svg"
import {NavLink} from "react-router";
import {getCurrentUser} from "../../api/userApi.ts";
import keycloak from "../../auth/keycloak.ts";
import type {User} from "../../models/User.ts";
import {disconnect} from "../../api/IbkrApi.ts";

export default function Sidebar(): ReactElement {
    const [user, setUser] = useState<User | null>(null);

    useEffect(() => {
        getCurrentUser()
            .then(setUser)
            .catch(console.error);
    }, [])

    const handleDisconnect = async () => {
        await disconnect();
    }
    return (
        <>
            <div className="
                w-20 md:w-25 lg:w-40
                shrink-0
                min-h-full
                bg-gray-800
                flex flex-col
                items-start
                border-r-2 border-gray-600
                pl-1
            ">
                <NavLink
                    className="flex flex-row w-full pt-2 items-center justify-center md:justify-start"
                    to="/"
                >
                    <img
                        src={logo}
                        alt="Trading logo"
                        className="h-10 w-10 object-contain shrink-0 ml-1"
                    />

                    <div className="hidden md:flex h-10 items-center justify-center font-semibold text-white">
                        Trading
                    </div>
                </NavLink>

                <div className = "flex-1 w-full pt-3 pr-1">
                    <NavigationElement text = "Portfolio" icon = {portfolioIcon} iconClassName= "h-5 object-contain" to="/portfolio/"/>
                    <NavigationElement text={"Statistics"} icon = {statisticsIcon} iconClassName="h-5 object-contain" to="/statistics/"/>
                </div>

                <div className ="flex flex-wrap justify-around w-full pb-5 items-center">
                    <span className="flex text-white">{user?.userName}</span>
                    <span className="flex">
                        <button
                            type={"button"}
                            onClick={()=> {
                                keycloak.logout();
                                handleDisconnect();
                            }}
                            className="hover:cursor-pointer bg-red-700 text-sm rounded-3xl p-2
                            text-white"
                        >
                            Logout
                        </button>
                    </span>
                </div>
            </div>
        </>
    )
}