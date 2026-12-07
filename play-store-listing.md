# Dashboard for Octopus Agile — Google Play Store Listing

## App name

Dashboard for Octopus Agile

## Short description (max 80 characters)

Open-source Octopus Agile tracker. Your data never leave your device.

## Full description

🔋 **The privacy-first way to track Octopus Energy Agile prices**

Dashboard for Octopus Agile is a beautiful, open-source companion for Octopus Energy Agile customers. See half-hourly electricity prices, analyse your usage, and find the cheapest slots — all without giving up your privacy.

**🔒 Your Data Never Leave Your Device**
No accounts. No sign-ups. No data collection. Everything — your API key, meter details, usage history, and preferences — is stored locally on your phone and never sent anywhere except directly to Octopus Energy's own API to fetch your tariff data. There are no remote servers, no cloud sync, and no third-party services. Your data never leave your device.

**🚫 No Ads, No Tracking, Ever**
This app is completely free with zero ads, zero analytics SDKs, and zero tracking. There are no in-app purchases, no premium tier, and no hidden costs. Your attention is not the product.

**💻 Fully Open Source**
The entire source code is publicly available and open for inspection. You can verify every permission, every network call, and every line of code. If you're a developer, contributions are welcome.

🔗 github.com/Chymaster/OctopusAgileDashboard

**⚡ Live Price Tracking**
See the current Agile price at a glance on a colour-coded gauge that compares against the Flexible Octopus reference rate. Green means cheap, amber means moderate, red means expensive — so you can decide in an instant whether to run the dishwasher now or wait.

**📊 Price Timeline**
A clear bar chart shows prices from 2 hours ago to 4 hours ahead, colour-coded so you can spot the cheapest slots coming up. Handles negative prices too — yes, you can get paid to use electricity.

**🌿 UK Grid Mix**
Curious how green your electricity is right now? A real-time donut chart shows the current fuel mix across the UK grid — wind, solar, gas, nuclear, and more — with the low-carbon percentage displayed prominently. Data refreshes every 15 minutes from National Grid ESO.

**📈 Dashboard Analytics**
Connect your Octopus Energy account to unlock detailed historical analysis:
• Total cost, usage, and average price over any time range (7 days, 1 month, 6 months, 1 year, or custom dates)
• Dual-axis chart combining price bars with your actual consumption line — both colour-coded into green/amber/red price zones
• Automatically detects which Octopus tariff you are on — and which one you were on before — and prices every half-hour with the tariff that was actually in force at the time
• Tariff changes inside a range are marked on the chart, so you can see exactly where a switch happened
• Calendar-aligned bins (daily for 7D, monthly for 6M/1Y) so bars align with natural billing periods
• Cost chart with stacked zone-breakdown bars showing how much you spent in cheap, moderate, and expensive price bands
• Cost breakdown with donut chart separating usage costs from standing charges, plus per-zone usage cost split
• Usage zone analysis showing how much of your consumption fell in each price band

**💷 Tariff Comparison**
Wondering if you're on the right tariff? Compare what you actually paid against other Octopus tariffs over any time range, and see how much you would have saved — or lost. The comparison uses your real tariff history, so a range that spans a switch is compared exactly as it was billed. Tap any bar for a full breakdown of savings and usage, switch the chart between total saving, average unit saving, and usage, and browse both currently available and historical tariffs with a built-in search. Tap the total saving figure to compare your current plan against another side by side.

**🔮 Future Prices**
Plan ahead with a full price schedule up to 2 days in the future. Prices are grouped by date with the current slot highlighted, so you can find the best time to charge your EV, run your heat pump, or do the laundry.

**⚙️ Fully Configurable**
• Adjust the green/amber and amber/red price thresholds to match your own definition of "cheap"
• Your tariff is detected automatically from your account; a manual override is there if you need it
• Prices work for every half-hourly Octopus tariff — Agile, Cosy, Go, Flexible, fixed and Tracker — not just Agile (Economy 7 and four-rate EV tariffs are not yet supported)
• Supports all UK distribution regions
• Works without entering any credentials — public price data is free for everyone

## What's new

• Prices for every tariff type now line up on the same half-hourly grid — Cosy, fixed-rate, Flexible, Go and Tracker schedules are expanded correctly instead of showing one rate across the day
• Octopus Go and Tracker cheap and standard periods are priced at the right times
• Economy 7 and four-rate EV tariffs now show a clear "not supported" message instead of failing silently
• Faster, lighter refreshes: only missing price slots are downloaded, and large ranges no longer reload everything
• Smaller internal clean-up and reliability fixes
