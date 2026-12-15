import {useEffect, useState} from "react";
import {isIbkrConnected} from "../api/IbkrApi.ts";

export default function useIbkrConnection() {
    // ============================================================
    // Field(s)
    // ============================================================

    const [connected, setConnected] = useState<boolean>(false);

    // ============================================================
    // UseEffect(s)
    // ============================================================

    useEffect(() => {
        let active = true;

        const checkConnection = async () => {
            const isConnected = await isIbkrConnected();
            if (active) {
                setConnected(isConnected);
            }
        };

        void checkConnection();

        return () => {
            active = false;
        };
    }, []);

    return {connected};
}