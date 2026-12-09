import React, {useEffect, useState} from "react";
import {useUtil} from "../../GlobalProviders/Util/useUtil.ts";

interface AnimatedBannerProps {
    text: string;
    onAnimationEnd?: () => void;
    delay?: number;
    color: string;
    z?: string;
}

const AnimatedBanner: React.FC<AnimatedBannerProps> = ({ text, onAnimationEnd, delay, color, z }) => {

    const [animation, setAnimation] = useState<string>('animate-toastIn');
    const {lowerBar, mobileWidth} = useUtil();

    useEffect(() => {
        if (delay && onAnimationEnd) {
            const hideTimer = setTimeout(() => {     //banner hides
                onAnimationEnd();
            }, delay + 300)
            const slideOutTimer = setTimeout(() => {  //banner gets second animation
                setAnimation('animate-toastOut');
            }, delay);

            return () => {
                clearTimeout(hideTimer)
                clearTimeout(slideOutTimer);
            };
        }
    }, [delay, onAnimationEnd]);

    return (
        <div className={`flex justify-center fixed left-0 right-0 px-4 pointer-events-none
        ${lowerBar && mobileWidth ? "bottom-16 transition-all duration-300 ease-out" : "bottom-4 m:bottom-6"} ${z}`}>
            <div className={`max-w-2xl ${color} rounded-2xl shadow-lg ring-1 ring-black/10 pointer-events-auto ${animation}`}>
                <p className="px-6 py-4 text-lg m:text-xl font-medium text-center">
                    {text}
                </p>
            </div>
        </div>
    )
}

export default AnimatedBanner