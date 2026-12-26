# Bundled libraries

The jar carries these libraries unmodified in `META-INF/legacyconnector/libs/`, one folder each. They are handed to the game only when an old mod
needs them and nothing else in the game provides them. `THIRD_PARTY_NOTICES.md` is the notice file of upstream; where its version of a library differs, the version here is the one in this jar.

| Library | Version | License | Source |
|---|---|---|---|
| Trove (`net.sf.trove4j:trove4j`) | 3.0.3 | LGPL 2.1 | https://central.sonatype.com/artifact/net.sf.trove4j/trove4j/3.0.3 |
| JvmDowngrader Java API (`xyz.wagyourtail.jvmdowngrader`) | 2.0.1 | LGPL 2.1 | https://github.com/unimined/JvmDowngrader |
| vecmath (`javax.vecmath:vecmath`) | 1.5.2 | GPL 2 with the Classpath exception | https://central.sonatype.com/artifact/javax.vecmath/vecmath/1.5.2 |
| Scala library and reflect | 2.11.1, 2.10.3 | BSD 3-Clause | https://github.com/scala/scala |
| scala-xml, scala-parser-combinators | 1.0.2, 1.0.1 | BSD 3-Clause | https://github.com/scala |
| Typesafe Config | 1.2.1 | Apache 2.0 | https://github.com/lightbend/config |
| Akka actor | 2.3.3 | Apache 2.0 | https://github.com/akka/akka |
| Netty HTTP codec | 4.1.82.Final | Apache 2.0 | https://github.com/netty/netty |
| Apache Commons Codec | 1.16.0 | Apache 2.0 | https://commons.apache.org/proper/commons-codec/ |
| Argo | 3.5 | Apache 2.0 | https://central.sonatype.com/artifact/net.sourceforge.argo/argo/3.5 |
| Jakarta Activation | 1.2.2 | EDL 1.0 (BSD 3-Clause) | https://github.com/jakartaee/jaf-api |
| Jakarta XML Binding API | 2.3.3 | EDL 1.0 (BSD 3-Clause) | https://github.com/jakartaee/jaxb-api |
| JAXB implementation | 2.3.9 | EDL 1.0 (BSD 3-Clause) | https://github.com/eclipse-ee4j/jaxb-ri |
| MixinExtras | 0.5.0 | MIT | https://github.com/LlamaLad7/MixinExtras |
| LZMA SDK for Java (`lzma:lzma`) | 0.0.1 | Public domain (LZMA SDK) | https://www.7-zip.org/sdk.html |

License texts: https://www.gnu.org/licenses/old-licenses/lgpl-2.1.txt, https://www.gnu.org/licenses/old-licenses/gpl-2.0.txt (with the
[Classpath exception](https://www.gnu.org/software/classpath/license.html)), https://www.apache.org/licenses/LICENSE-2.0,
https://www.eclipse.org/org/documents/edl-v10.php, https://opensource.org/license/bsd-3-clause.
The libraries that ship their own license files keep them in their folder.
