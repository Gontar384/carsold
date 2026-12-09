import React from "react";
import {FontAwesomeIcon} from "@fortawesome/react-fontawesome";
import {faCheck} from "@fortawesome/free-solid-svg-icons";
import {useLanguage} from "../../../GlobalProviders/Language/useLanguage.ts";

const Aside: React.FC = () => {
    const {t} = useLanguage();
    const features = [t("aside1"), t("aside2"), t("aside3"), t("aside4"), t("aside5"), t("aside6")];

    return (
        <aside className="relative flex flex-col w-full h-full max-w-[750px] lg:max-w-[900px] min-h-[480px] m:min-h-[620px] overflow-hidden sm:rounded-2xl
        bg-lowLime bg-[url('/AsideBackground.png')] bg-center bg-cover">
            <div className="absolute inset-0 bg-gradient-to-b from-black/80 via-black/50 to-black/10"></div>
            <div className="relative flex flex-col p-5 m:p-8 text-white">
                <h2 className="text-2xl m:text-3xl mb-5 font-bold">{t("aside8")}</h2>
                <ul className="flex flex-col gap-2.5 list-none">
                    {features.map((feature, index) => (
                        <li key={index} className="flex flex-row items-start gap-3 text-base m:text-xl">
                            <span className="flex items-center justify-center shrink-0 w-6 h-6 m:w-7 m:h-7 mt-[1px] rounded-full bg-lime text-black text-xs m:text-sm">
                                <FontAwesomeIcon icon={faCheck}/>
                            </span>
                            {feature}
                        </li>
                    ))}
                </ul>
            </div>
        </aside>
    )
}

export default Aside
