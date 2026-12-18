package com.novavault.wallet.core.database.model

import com.novavault.wallet.core.database.entity.TokenCatalogEntity

/**
 * Verified seed catalog of real TRON Mainnet TRC-20 tokens, compiled into the
 * app so the Balance Studio asset picker works offline and never shows
 * placeholder data.
 *
 * Provenance: every row was generated from live provider data and verified
 * against BOTH the Tronscan TRC-20 directory (contract lookup returns the
 * same symbol/name/decimals) and the CoinGecko TRON-ecosystem listing
 * (contract + decimal place). Contract addresses are checksum-validated at
 * insert time. Nothing in this list is invented; rows are refreshed at
 * runtime by [com.novavault.wallet.core.database.data.TokenCatalogRepository].
 *
 * Verified: Token identities only. Quantities/prices used in Balance Studio
 * remain simulated.
 */
object TronSeedCatalog {

    data class SeedToken(
        val contract: String,
        val symbol: String,
        val name: String,
        val decimals: Int,
        val logoUrl: String?,
        val stablecoin: Boolean,
        val holdersCount: Long?,
    ) {
        /** Seed rows are always VERIFIED token identities. */
        fun toEntity(): TokenCatalogEntity = TokenCatalogEntity(
            contract = contract,
            symbol = symbol,
            name = name,
            decimals = decimals,
            logoUrl = logoUrl,
            verified = true,
            stablecoin = stablecoin,
            holdersCount = holdersCount,
            updatedAt = 0L,
            source = SOURCE,
        )

        companion object {
            const val SOURCE = "seed"
        }
    }

    /** Display order: holders descending. */
    val entries: List<SeedToken> = listOf(
        SeedToken("TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t", "USDT", "Tether USD", 6, "https://static.tronscan.org/production/logo/usdtlogo.png", true, 76994117L),
        SeedToken("TFczxzPhnThNSqr5by8tvxsdCFRRz6cPNq", "NFT", "AINFT", 6, "https://static.tronscan.org/production/upload/logo/TFczxzPhnThNSqr5by8tvxsdCFRRz6cPNq.png", false, 2154815L),
        SeedToken("TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7", "WIN", "WINkLink", 6, "https://static.tronscan.org/profile_images/JKtJTydD_400x400.jpg", false, 811935L),
        SeedToken("TXL6rJbvmjD46zeN1JssfgxvSo99qC8MRT", "SUNDOG", "Sundog", 18, "https://static.tronscan.org/production/upload/logo/new/sun/thumb/TXL6rJbvmjD46zeN1JssfgxvSo99qC8MRT.png", false, 517489L),
        SeedToken("TXDk8mbtRbXeYuMNS83CfKPaYYT8XWv9Hz", "USDD", "Decentralized USD", 18, "https://static.tronscan.org/production/upload/logo/new/TXDk8mbtRbXeYuMNS83CfKPaYYT8XWv9Hz.png", true, 468045L),
        SeedToken("TCFLL5dx5ZJdKnWuesXxi1VPwjLVmWZZy9", "JST", "JUST", 18, "https://static.tronscan.org/production/logo/just_icon.png", false, 441904L),
        SeedToken("TEkxiTehnzSmSe2XqrBj4w32RUN966rdz8", "USDC", "USD Coin Old", 6, "https://static.tronscan.org/production/upload/logo/TEkxiTehnzSmSe2XqrBj4w32RUN966rdz81.png", true, 382285L),
        SeedToken("TUpMhErZL2fhh4sVNULAbNKLokS4GjC1F4", "TUSD", "TrueUSD", 18, "https://static.tronscan.org/production/logo/TUpMhErZL2fhh4sVNULAbNKLokS4GjC1F4.png", true, 312435L),
        SeedToken("TAFjULxiVgT4qWk6UZwjqwZXTSaGaqnVp4", "BTT", "BitTorrent", 18, "https://static.tronscan.org/production/logo/1002000.png", false, 252736L),
        SeedToken("TD74cpU4JfMKhuWVs6uKYXKUy8nvC6EQ95", "AZNT", "AZNT", 6, "https://static.tronscan.org/production/upload/logo/TD74cpU4JfMKhuWVs6uKYXKUy8nvC6EQ95.png?t=1646979465517", false, 160899L),
        SeedToken("TDk91SWz2GvwfZwMTGX21d4ngUUH8YZZAv", "OSK", "OSK", 18, "https://static.tronscan.org/production/upload/logo/TDk91SWz2GvwfZwMTGX21d4ngUUH8YZZAv.png?t=1611479452774", false, 153458L),
        SeedToken("TPFqcBAaaUMCSVRCqPaQ9QnzKhmuoLR6Rc", "USD1", "World Liberty Financial USD", 18, "https://static.tronscan.org/production/upload/logo/new/TPFqcBAaaUMCSVRCqPaQ9QnzKhmuoLR6Rc.png", true, 103645L),
        SeedToken("TSSMHYeV2uE9qYH95DqyoCuNCzEL1NvU3S", "SUN", "SUN", 18, "https://static.tronscan.org/production/logo/TSSMHYeV2uE9qYH95DqyoCuNCzEL1NvU3S.png", false, 83186L),
        SeedToken("TKfjV9RNKJJCqPvBtK8L7Knykh7DNWvnYt", "WBTT", "Wrapped BTT", 6, "https://static.tronscan.org/production/logo/TKfjV9RNKJJCqPvBtK8L7Knykh7DNWvnYt.png", false, 47178L),
        SeedToken("TN7zQd2oCCguSQykZ437tZzLEaGJ7EGyha", "JFI", "JackPool.finance", 18, null, false, 44584L),
        SeedToken("TN3W4H6rK2ce4vX9YnFQHwKENnHjoxb3m9", "BTCT", "Bitcoin", 8, "https://static.tronscan.org/production/logo/TN3W4H6rK2ce4vX9YnFQHwKENnHjoxb3m9.png", false, 43963L),
        SeedToken("THb4CqiFdwNHsWsQCs4JhzwjMWys4aqCbF", "WETH", "Ethereum", 18, "https://static.tronscan.org/production/logo/THb4CqiFdwNHsWsQCs4JhzwjMWys4aqCbF.png", false, 27979L),
        SeedToken("TUPM7K8REVzD2UdV4R5fe5M8XbnR2DdoJ6", "HTX", "HTX", 18, "https://static.tronscan.org/production/upload/logo/new/HTX.png", false, 25569L),
        SeedToken("TSig7sWzEL2K83mkJMQtbyPpiVSbR6pZnb", "IVFUN", "Invest Zone", 18, "https://static.tronscan.org/production/upload/logo/new/TSig7sWzEL2K83mkJMQtbyPpiVSbR6pZnb.png?t=1725811991986", false, 24136L),
        SeedToken("TMwFHYXLJaRUPeW6421aqXL4ZEzPRFGkGT", "USDJ", "JUST Stablecoin", 18, "https://static.tronscan.org/production/logo/usdj.png", true, 21834L),
        SeedToken("TP3prcvQknVthrVnn281cKST56eWiLgJJM", "SUNWUKONG", "SunWukong", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TP3prcvQknVthrVnn281cKST56eWiLgJJM.png", false, 18618L),
        SeedToken("TU3kjFuhtEo42tsCBtfYUAZxoqQ4yuSLQ5", "STRX", "Staked TRX", 18, "https://static.tronscan.org/production/upload/logo/new/TU3kjFuhtEo42tsCBtfYUAZxoqQ4yuSLQ5.png", false, 16025L),
        SeedToken("TAt4ufXFaHZAEV44ev7onThjTnF61SEaEM", "BULL", "Tron Bull", 18, "https://static.tronscan.org/production/upload/logo/new/TAt4ufXFaHZAEV44ev7onThjTnF61SEaEM.png?t=1724787343170", false, 15057L),
        SeedToken("TNUC9Qb1rRpS5CbWLmNMxXBjyFoydXjWFR", "WTRX", "Wrapped TRX", 6, "https://static.tronscan.org/production/upload/logo/TNUC9Qb1rRpS5CbWLmNMxXBjyFoydXjWFR.png?t=1598430824415", false, 14819L),
        SeedToken("TXBcx59eDVndV5upFQnTR2xdvqFd5reXET", "BPX", "BLACK PHOENIX", 18, "https://static.tronscan.org/production/upload/logo/TXBcx59eDVndV5upFQnTR2xdvqFd5reXET.jpeg?t=1618226737772", false, 13668L),
        SeedToken("TPeoxx1VhUMnAUyjwWfximDYFDQaxNQQ45", "TBULL", "Tron Bull", 18, "https://static.tronscan.org/production/upload/logo/TPeoxx1VhUMnAUyjwWfximDYFDQaxNQQ45.jpg", false, 12798L),
        SeedToken("TX5eXdf8458bZ77fk8xdvUgiQmC3L93iv7", "PUSS", "PUSS", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TX5eXdf8458bZ77fk8xdvUgiQmC3L93iv7.png", false, 10263L),
        SeedToken("TGkxzkDKyMeq2T7edKnyjZoFypyzjkkssq", "WSTUSDT", "Wrapped Staked USDT", 18, "https://static.tronscan.org/production/upload/logo/new/wstusdt.png", false, 8708L),
        SeedToken("TEfg1LnM3yApCjAgax35wDg6SRpmZFuQS3", "MWD", "MEW-WOOF-DAO", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TEfg1LnM3yApCjAgax35wDg6SRpmZFuQS3.jpeg", false, 8485L),
        SeedToken("TMacq4TDUw5q8NFBwmbY4RLXvzvG5JTkvi", "PEPEONTRON", "PePe", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TMacq4TDUw5q8NFBwmbY4RLXvzvG5JTkvi.jpeg", false, 8324L),
        SeedToken("TR95WcjR78Y4puyv8BkbFuxaf4WcvmmPpd", "BIAO", "Biaoqing", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TR95WcjR78Y4puyv8BkbFuxaf4WcvmmPpd.jpeg", false, 6846L),
        SeedToken("TAzpJHxxgJd8f5AKjzndEndH3S9pzNUM5W", "SUNPEPE", "sunpepe", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TAzpJHxxgJd8f5AKjzndEndH3S9pzNUM5W.jpeg", false, 6620L),
        SeedToken("TDxL4V5LE6TYSFXSCWJkkSsCYbgmrDnTer", "SZN", "szn", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TDxL4V5LE6TYSFXSCWJkkSsCYbgmrDnTer.jpeg", false, 6362L),
        SeedToken("TJvwMR3RjHc8jA9QwwjWGANrR3Y4scLSZm", "ROCK", "ROCK", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TJvwMR3RjHc8jA9QwwjWGANrR3Y4scLSZm.jpeg", false, 5914L),
        SeedToken("TPUZseUsV89tM157aLfkuKYEaRKzBirmRb", "ZAPO", "ZAPO", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TPUZseUsV89tM157aLfkuKYEaRKzBirmRb.png", false, 4283L),
        SeedToken("TKaPzvnXD9Tb2E5XHb54vwDCyHz2LbKAnc", "USDWON", "Won Chang", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TKaPzvnXD9Tb2E5XHb54vwDCyHz2LbKAnc.png", false, 3586L),
        SeedToken("TBk4dXtfo6j3rxPc1VJDhA7BsVi2XHK1bi", "SUNLION", "SUN LION", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TBk4dXtfo6j3rxPc1VJDhA7BsVi2XHK1bi.jpeg", false, 3469L),
        SeedToken("THvqUNvSRvV1DRJ9wuugBVKeq3rFxpxJej", "KNIGHT", "Darkness", 18, "https://static.tronscan.org/production/upload/logo/new/sun/Knight_TU17mp_J4B03fPMWRSx.png", false, 3423L),
        SeedToken("TKmrM2UUNcTsC5UjiujDHwzRAmzzTJDcYd", "CSUN", "Caprisun", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TKmrM2UUNcTsC5UjiujDHwzRAmzzTJDcYd.jpeg", false, 3099L),
        SeedToken("TLomkn2JKndsKM5c8g8cKnzAiGpGyUUxaR", "SWED", "SWEDEN", 6, "https://static.tronscan.org/production/upload/logo/new/TLomkn2JKndsKM5c8g8cKnzAiGpGyUUxaR.png?t=1746822539520", false, 1833L),
        SeedToken("TWcDDx1Q6QEoBrJi9qehtZnD4vcXXuVLer", "POL", "Proof Of Liquidity", 8, "https://static.tronscan.org/production/upload/logo/TWcDDx1Q6QEoBrJi9qehtZnD4vcXXuVLer.jpeg?t=1574064460666", false, 1732L),
        SeedToken("TKg1nGjtWYDcf1HNTSNQtwGwNAuTxd1X2A", "CMCX", "CORE MultiChain Token", 18, "https://static.tronscan.org/production/upload/logo/TKg1nGjtWYDcf1HNTSNQtwGwNAuTxd1X2A.png?t=1621427063535", false, 1340L),
        SeedToken("TL7RJPC7zqpj9B2F4RRc4mk4YpzuVrd4Ar", "CBP", "CASHBACKPRO", 6, "https://static.tronscan.org/production/upload/logo/TL7RJPC7zqpj9B2F4RRc4mk4YpzuVrd4Ar.png?t=1614221749116", false, 876L),
        SeedToken("TVHH59uHVpHzLDMFFpUgCx2dNAQqCzPhcR", "JM", "J U S T M O N E Y", 8, "https://static.tronscan.org/production/upload/logo/new/TVHH59uHVpHzLDMFFpUgCx2dNAQqCzPhcR.png?t=1744398147665", false, 868L),
        SeedToken("TU27Dr5XkPP4SrEiQevp2zrASCNCvQqzEA", "TRON", "Captain TRON", 18, "https://static.tronscan.org/production/upload/logo/new/sun/TU27Dr5XkPP4SrEiQevp2zrASCNCvQqzEA.webp", false, 867L),
        SeedToken("TFptbWaARrWTX5Yvy3gNG5Lm8BmhPx82Bt", "WBT", "WBT", 8, "https://static.tronscan.org/production/upload/logo/new/TFptbWaARrWTX5Yvy3gNG5Lm8BmhPx82Bt.png?t=1662133055953", false, 358L),
        SeedToken("TFNirp6PbqYE1ZTtWuCMUKJWLNZkoCoeFJ", "U", "United Stables", 17, "https://static.tronscan.org/production/upload/logo/new/TFNirp6PbqYE1ZTtWuCMUKJWLNZkoCoeFJ.png", true, 168L),
        SeedToken("TYhWwKpw43ENFWBTGpzLHn3882f2au7SMi", "WBTC", "Wrapped BTC", 8, "https://static.tronscan.org/production/upload/logo/new/TYhWwKpw43ENFWBTGpzLHn3882f2au7SMi.png?t=1755231610872", false, 142L),
    )
}
