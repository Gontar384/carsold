import React, {useEffect, useState} from "react";
import LayOut from "../../LayOut/LayOut.tsx";
import {fetchRandomOffers} from "../../ApiCalls/Services/OfferService.ts";
import {FetchedOffer, UpdatedOffer} from "../AccountDetails/Content/MyOffers/MyOffers.tsx";
import SmallOfferDisplay from "../AccountDetails/Content/MyOffers/Atomic/SmallOfferDisplay.tsx";
import HomeOfferLoading from "../../Additional/Loading/HomeOfferLoading.tsx";
import {FontAwesomeIcon} from "@fortawesome/react-fontawesome";
import {faArrowRight, faComments, faMagnifyingGlass, faPlus, faShieldHalved, faTag} from "@fortawesome/free-solid-svg-icons";
import {Link} from "react-router-dom";
import {useLanguage} from "../../GlobalProviders/Language/useLanguage.ts";

const Home: React.FC = () => {
    const [offers, setOffers] = useState<UpdatedOffer[]>([]);
    const [fetched, setFetched] = useState<boolean>(false);
    const {t} = useLanguage();

    useEffect(() => {
        document.title = `CARSOLD | ${t("tabTitle1")}`
    }, [t]);

    useEffect(() => {
        const handleFetchRandomOffers = async () => {
            try {
                const randomOffers = await fetchRandomOffers();
                if (randomOffers.data) {
                    const formattedOffers: UpdatedOffer[] = randomOffers.data.map((offer: FetchedOffer) => ({
                        id: offer.id ?? "",
                        title: offer.title ?? "",
                        photoUrl: offer.photoUrl ?? "",
                        price: String(offer.price ?? ""),
                        currency: offer.currency ?? "",
                        power: String(offer.power ?? ""),
                        capacity: String(offer.capacity ?? ""),
                        transmission: offer.transmission ?? "",
                        fuel: offer.fuel ?? "",
                        mileage: String(offer.mileage ?? ""),
                        year: String(offer.year ?? ""),
                    }));
                    setOffers(formattedOffers);
                }
            } catch (error) {
                console.error("Could not fetch random offers: ", error);
            } finally {
                setFetched(true);
            }
        };
        handleFetchRandomOffers();
    }, []); //fetches random offers

    const features = [
        {icon: faTag, title: t("home6"), text: t("home7")},
        {icon: faComments, title: t("home8"), text: t("home9")},
        {icon: faShieldHalved, title: t("home10"), text: t("home11")},
    ];

    return (
        <LayOut>
            <div className="flex flex-col items-center w-full gap-6 m:gap-10">
                <section className="relative flex items-center w-full max-w-[1300px] min-h-[440px] m:min-h-[520px] overflow-hidden xl:rounded-2xl
                bg-[url('/AsideBackground.png')] bg-cover bg-[position:center_80%] animate-appearFastRev">
                    <div className="absolute inset-0 bg-black/65 md:bg-transparent md:bg-gradient-to-r md:from-black/85 md:via-black/55 md:to-transparent"></div>
                    <div className="relative flex flex-col max-w-[680px] px-5 m:px-12 py-12 text-white">
                        <p className="w-fit rounded-full bg-lime px-3 py-1 text-xs m:text-sm font-semibold text-black">
                            {t("home1")}
                        </p>
                        <h1 className="mt-5 text-3xl m:text-5xl font-bold leading-tight">{t("home2")}</h1>
                        <p className="mt-4 text-base m:text-xl text-white/85">{t("home3")}</p>
                        <div className="flex flex-wrap gap-3 mt-8">
                            <Link className="flex items-center gap-2 rounded-lg bg-lime px-5 py-3 text-base m:text-lg font-semibold text-black
                            hover:brightness-95 transition" to={"/search?page=0&size=10"}>
                                <FontAwesomeIcon icon={faMagnifyingGlass}/>
                                {t("home4")}
                            </Link>
                            <Link className="flex items-center gap-2 rounded-lg border border-white/70 px-5 py-3 text-base m:text-lg font-semibold
                            hover:bg-white/10 transition" to={"/addingOffer"}>
                                <FontAwesomeIcon icon={faPlus}/>
                                {t("home5")}
                            </Link>
                        </div>
                    </div>
                </section>
                <section className="grid grid-cols-1 md:grid-cols-3 gap-3 m:gap-4 w-full max-w-[1300px] px-3 xl:px-0">
                    {features.map((feature, index) => (
                        <div key={index} className="flex flex-col gap-2 rounded-xl bg-surface p-5 m:p-6">
                            <div className="flex items-center justify-center w-10 h-10 m:w-12 m:h-12 rounded-full bg-lime">
                                <FontAwesomeIcon icon={feature.icon} className="text-lg m:text-xl"/>
                            </div>
                            <h2 className="mt-2 text-lg m:text-xl font-semibold">{feature.title}</h2>
                            <p className="text-sm m:text-base text-gray-600">{feature.text}</p>
                        </div>
                    ))}
                </section>
                <section className="flex flex-col items-center w-full max-w-[1300px] bg-surface xl:rounded-2xl px-3 m:px-8 py-8 m:py-10">
                    <div className="flex flex-row items-end justify-between gap-4 w-full max-w-[760px]">
                        <h2 className="text-2xl m:text-3xl font-bold">{t("home12")}</h2>
                        <Link className="flex items-center gap-2 text-sm m:text-base font-semibold text-darkLime hover:underline whitespace-nowrap"
                              to={"/search?page=0&size=10"}>
                            {t("home13")}
                            <FontAwesomeIcon icon={faArrowRight}/>
                        </Link>
                    </div>
                    <div className="w-full max-w-[760px]">
                        {fetched ? offers.slice(0, 3).map((offer) => (
                            <SmallOfferDisplay key={offer.id} type="search" offer={offer}/>
                        )) : [0, 1, 2].map((index) => (
                            <HomeOfferLoading key={index}/>
                        ))}
                    </div>
                </section>
            </div>
        </LayOut>
    )
};

export default Home
