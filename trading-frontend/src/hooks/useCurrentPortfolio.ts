import {useEffect, useState} from "react";
import type Portfolio from "../models/Portfolio.ts";
import {getPortfolio} from "../api/portfolioApi.ts";

export default function useCurrentPortfolio() {
    // ============================================================
    // Field(s)
    // ============================================================

    const [portfolio, setPortfolio] = useState<Portfolio | null>(null);

    // ============================================================
    // UseEffect(s)
    // ============================================================

    useEffect(() => {
        getPortfolio().then(setPortfolio);
    }, []);

    // ============================================================
    // Return
    // ============================================================
    return {portfolio};
}