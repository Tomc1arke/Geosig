> School of Computing
>
> CA326 Year 3 Project Proposal Form

**SECTION** **A** **Project** **Title:** Geosig

**Student** **1** **Name:** Conor Farrell **Student** **2** **Name:**
Tom Clarke

**ID** **Number:** 22486486 **ID** **Number:** 22388923

**Staﬀ** **Member** **Consulted:** Stephen Blott

**<u>Description</u>**

Our intention behind Geosig is to protect consumers from criminals
tampering with public QR codes in public places and replacing them with
their own fraudulent codes unauthorised by the administrative body of
the location. For example, in a <u>[viral TikTok
clip](https://vm.tiktok.com/ZGde3btsB/),</u> members of the public
noticed someone had covered a parking ticket booth QR code with their
own QR code sticker, redirecting drivers to a scam website.

Our goal is to put an end to this, here’s how:

We Plan on providing a registry for legitimate administrators to provide
the geo location, and the data of their qr code to be stored in our
system.

And for the public, we intend to have an interface within our mobile
application that leverages the rear-facing camera on their device to
scan the qr code.

This means that if a criminal inserts their own QR code in a registered
location, customers using our app will not be redirected to a webpage,
protecting them from fraud.

**2** **things** **must** **occur** **for** **the** **user** **to**
**be** **redirected** **to** **the** **admin’s** **legitimate**
**landing** **page**:

> 1\. They must be located in the location registered by the admin while
> using the app.
>
> 2\. The corresponding QR code scanned through the app must match the
> respective code data registered alongside the geolocation.

The data provided from the admins will be encrypted and stored for
veriﬁcation when the user wishes to scan a QR code, this prevents ‘bad
actors’ from circumventing our system by using fraudulent metadata to
impersonate our pair keys.

Also we’ll incorporate existing security mechanisms like Google 2fa to
add another layer of security to protect users.

**<u>Division of work</u>**

||
||
||
||

**<u>Programming Languages</u>** ➢ Python

> ➢ Javascript ➢ Java

Perhaps: ➢ Ruby ➢ C

**<u>Programming Tools</u>**

> ➢ Java Compiler: IntelliJ IDEA ➢ Java encryption libraries
>
> ➢ VSCode
>
> ➢ MySQL (For Database)
>
> ➢ Apache Tomcat (web server) ➢ Android Studio (app emulation) ➢ Gitlab
> (organisation)
>
> ➢ OAuth2 (SSL protection) ➢ openssl (For HTTP)
>
> ➢ Swagger (API Help)

**<u>Learning Challenges</u>**

> ➢ Android Studio ➢ Apache Tomcat
>
> ➢ Java encryption Libraries ➢ Ruby
>
> ➢ SSL/HTTP Related Tasks

**<u>Hardware / software platform</u>** ➢ Android - User Front-end

> ➢ PC Windows - Admin Front-end for ‘geo/code pair’ registration
