
import { useState } from "react";
import {
  Users,
  UserPlus,
  TrendingUp,
  Search,
} from "lucide-react";

import { useTranslation } from "react-i18next";

import "./Audience.css";

function Audience() {
  const { t } = useTranslation();

  const [search, setSearch] = useState("");

  const audienceStats = [
    { title: t("totalAudience"), value: "2,500", icon: Users },
    { title: t("newFollowers"), value: "120", icon: UserPlus },
    { title: t("audienceGrowth"), value: "+12%", icon: TrendingUp },
  ];

  return (
    <div className="audience-page">
      <header className="audience-header">
        <div>
          <h1>{t("audience")}</h1>
          <p>{t("audienceDescription")}</p>
        </div>
      </header>

      <section className="audience-stats">
        {audienceStats.map((stat) => {
          const Icon = stat.icon;

          return (
            <div className="audience-card" key={stat.title}>
              <Icon size={24} />
              <span>{stat.title}</span>
              <h2>{stat.value}</h2>
            </div>
          );
        })}
      </section>

      <section className="audience-content">
        <h2>{t("audienceOverview")}</h2>

        <div className="audience-search">
          <Search size={18} />

          <input
            type="text"
            placeholder={t("searchAudience")}
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
        </div>

        <p>
          {t("audienceInsights")}
        </p>

        <p className="audience-demo">
          {t("audienceDemo")}
        </p>
      </section>
    </div>
  );
}

export default Audience;
