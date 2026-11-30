import {type ReactElement} from "react";

import TraderList from "../components/elements/lists/TraderList.tsx";
import useCurrentPortfolio from "../hooks/useCurrentPortfolio.ts";

export default function TraderPage(): ReactElement {

    const { portfolio } = useCurrentPortfolio();

    return(
        <div className = "bg-surface min-w-full min-h-full p-10">
            {!portfolio ? (
                <>
                </>
            ): (
                <TraderList portfolio={portfolio} />
            )}
        </div>
    )
}