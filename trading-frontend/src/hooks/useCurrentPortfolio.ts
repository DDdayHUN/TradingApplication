import {useEffect, useState} from "react";
import type Portfolio from "../models/Portfolio.ts";
import {getPortfolio} from "../api/portfolioApi.ts";

export default function useCurrentPortfolio() {
    const [portfolio, setPortfolio] = useState<Portfolio | null>(null);
    useEffect(() => {
        getPortfolio().then(setPortfolio);
    }, []);

    return {portfolio};
}