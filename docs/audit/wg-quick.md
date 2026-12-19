# G1: actual WireGuard 1.0.20260102 parser behavior

Downloaded the pinned tunnel AAR from Maven Central, extracted classes.jar and called the actual `com.wireguard.config.Interface.parse(List.of(line))` on each directive in isolation on JDK 17. The parser rejected each before key/address parsing:
```
PreUp: INTERFACE TOP_LEVEL UNKNOWN_ATTRIBUTE
PostUp: INTERFACE TOP_LEVEL UNKNOWN_ATTRIBUTE
PreDown: INTERFACE TOP_LEVEL UNKNOWN_ATTRIBUTE
PostDown: INTERFACE TOP_LEVEL UNKNOWN_ATTRIBUTE
Table: INTERFACE TOP_LEVEL UNKNOWN_ATTRIBUTE
SaveConfig: INTERFACE TOP_LEVEL UNKNOWN_ATTRIBUTE
```
Full native config parser also requires Android's Build.VERSION class, which is not available in bare JVM. Do not treat the probe as an Android connection test. The core red/green test uses a self-hosted-style config containing iptables hooks; only sanitized raw config survives import. No shell commands are executed or saved. Notices contain only fixed field names.
