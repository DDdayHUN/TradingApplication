import {useEffect, useState} from "react";
import {connect, isIbkrConnected} from "../api/IbkrApi.ts";

export default function useIbkrConnection(
    port: number = 4002
) {
    // ============================================================
    // Field(s)
    // ============================================================

    const [connected, setConnected] = useState<boolean>(false);
    const [connecting, setConnecting] = useState<boolean>(true);
    const [error, setError] = useState<number>();

    // ============================================================
    // UseEffect(s)
    // ============================================================

    useEffect(() => {
        let active = true;

        const connectIbkr = async () => {
            setConnecting(true);
            setError(undefined);
            try{
                const isConnected = await isIbkrConnected();

                if(!active) return;
                if(isConnected){
                    setConnected(true);
                    return;
                }

                const result = await connect({port});

                if(active) setConnected(result);
            }catch (error){
                if(!active) return;

                setConnected(false);

                if(error instanceof Response){
                    setError(error.status);
                }

                console.error("Ibkr Connection failed",error);
            }finally{
                if(active) setConnecting(false);
            }
        }

        void connectIbkr();

        return () => {
            active = false;
        }
    }, [port]);

    return {connected, connecting, error};
}