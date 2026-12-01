import {type ReactElement} from "react";

import TraderList from "../components/elements/lists/TraderList.tsx";
import useCurrentPortfolio from "../hooks/useCurrentPortfolio.ts";

export default function TraderPage(): ReactElement {
    // ============================================================
    // Field(s)
    // ============================================================

    const { portfolio } = useCurrentPortfolio();

    // ============================================================
    // Return
    // ============================================================

    return(
        <div className = "min-w-full min-h-full p-10">
            {!portfolio ? (
                <>
                </>
            ): (
                <TraderList portfolio={portfolio} />
            )}
        </div>
    )
}