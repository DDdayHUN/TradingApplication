import {useEffect, useState} from "react";
import {isIbkrConnected} from "../api/IbkrApi.ts";

export default function useIbkrConnection() {
    // ============================================================
    // Field(s)
    // ============================================================

    const [connected, setConnected] = useState<boolean>(false);
    const [error, setError] = useState<Response | null>(null);

    // ============================================================
    // UseEffect(s)
    // ============================================================

    useEffect(() => {
        let active = true;

        const checkConnection = async () => {
            try {
                const isConnected = await isIbkrConnected();
                if (active) {
                    setConnected(isConnected);
                    setError(null);
                }
            }catch (error) {
                if (!active) return;

                setConnected(false);

                if (error instanceof Response) {
                    setError(error);
                }
            }
        };

        void checkConnection();

        return () => {
            active = false;
        };
    }, []);

    return {connected, error};
}