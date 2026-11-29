import { useRive } from "@rive-app/react-canvas";
import animation from "../../assets/animation/ibkr.riv?url";

export default function IbkrRefreshAnimation() {

    const { RiveComponent } = useRive({
        src: animation,
        stateMachines: "State Machine 1",
        autoplay: true
    });

    return (
        <div className="w-50 h-30">
            <RiveComponent className="w-full h-full" />
        </div>
    );
}