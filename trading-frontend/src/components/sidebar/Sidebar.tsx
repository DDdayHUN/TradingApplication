import {type ReactElement, useState} from "react";
import NavigationElement from "../elements/button/NavigationElement.tsx";
import logo from "../../../public/logo.png"
import portfolioIcon from "../../assets/icons/portfolio.svg"
import statisticsIcon from "../../assets/icons/statistics.svg"
import {NavLink} from "react-router";
import keycloak from "../../auth/keycloak.ts";
import {disconnect} from "../../api/IbkrApi.ts";
import Button from "../elements/button/Button.tsx";
import useCurrentUser from "../../hooks/useCurrentUser.ts";

export default function Sidebar(): ReactElement {
    const [disconnecting, setDisconnecting] = useState<boolean>(false);
    const {user} = useCurrentUser();

    const handleDisconnect = async () => {
        setDisconnecting(true);
        await disconnect();
    }
    return (
        <>
            <div className="
                w-20 md:w-25 lg:w-48
                shrink-0 min-h-full
                flex flex-col
                bg-sidebar
                border-r border-divider
                p-2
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
                    <span className="text-white">{user?.userName}</span>
                    <span>
                        <Button
                            className = "hover:cursor-pointer bg-logout text-sm p-2 text-white"
                            onClick={() => {
                                void keycloak.logout();
                                void handleDisconnect();
                            }}
                            disabled={disconnecting}
                        >
                            Logout
                        </Button>
                    </span>
                </div>
            </div>
        </>
    )
}