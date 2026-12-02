"""Generate `SubscriberRegistry`: every `@EventBusSubscriber` class in the sources.

Forge found these by scanning mod jars. The port cannot afford a full classpath scan, so the list is
generated here and checked in.

Two lists are produced:

* `registerAll()` -- common subscribers, valid on both sides;
* `registerClient()` -- subscribers whose annotation names only `Dist.CLIENT`. A dedicated server
  cannot even *load* those classes (they reference client-only types), so the side is decided at
  generation time: inspecting the annotation at runtime requires loading the class, which is exactly
  what fails on a server.
"""
import glob
import io
import os
import re

PORT = 'src/main/java'
OUT = os.path.join(PORT, 'dev/xkmc/gensokyolegacy/init/SubscriberRegistry.java')

package_re = re.compile(r'^package\s+([\w.]+);', re.M)
class_re = re.compile(
    r'^(?:public\s+)?(?:final\s+|abstract\s+)?(?:class|interface|enum)\s+(\w+)', re.M)
subscriber_re = re.compile(r'^@(?:\w+\.)*EventBusSubscriber\b', re.M)

common, client = [], []
for path in glob.glob(os.path.join(PORT, 'dev/xkmc/**/*.java'), recursive=True):
    src = io.open(path, encoding='utf-8', errors='replace').read()
    m = subscriber_re.search(src)
    if not m:
        continue
    pkg = package_re.search(src)
    cls = class_re.search(src)
    if not (pkg and cls):
        continue
    name = pkg.group(1) + '.' + cls.group(1)
    end = src.find(')', m.end())
    args = src[m.end():end + 1] if end != -1 else ''
    if 'CLIENT' in args and 'SERVER' not in args:
        client.append(name)
    else:
        common.append(name)

common = sorted(set(common))
client = sorted(set(client))

body_common = '\n'.join('\t\t\t"%s",' % n for n in common)
body_client = '\n'.join('\t\t\t"%s",' % n for n in client)

src = '''package dev.xkmc.gensokyolegacy.init;

import net.minecraftforge.eventbus.impl.SimpleEventBus;

/**
 * Classes annotated with {@code @EventBusSubscriber}.
 *
 * <p>Forge discovered these by scanning mod jars and registered their {@code @SubscribeEvent}
 * methods automatically. The port cannot afford a full classpath scan at startup, so the list is
 * generated from the sources by {@code port/gen-subscribers.py} and registered explicitly. Any new
 * subscriber class must be regenerated into this list -- otherwise its handlers silently never run.
 *
 * <p>The list is split by side at generation time: a client-only subscriber cannot be loaded on a
 * dedicated server at all, so inspecting its annotation at runtime is not an option.
 */
public final class SubscriberRegistry {

	private SubscriberRegistry() {
	}

	public static void registerAll() {
		String[] classes = {
%s
		};
		register(classes, "event subscribers");
	}

	/** Client-only subscribers; called from the client entrypoint. */
	public static void registerClient() {
		String[] classes = {
%s
		};
		register(classes, "client event subscribers");
	}

	private static void register(String[] classes, String what) {
		int registered = 0;
		for (String name : classes) {
			try {
				SimpleEventBus.registerAnnotated(null, Class.forName(name, true,
						SubscriberRegistry.class.getClassLoader()));
				registered++;
			} catch (Throwable t) {
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.warn("Could not register {}: {}", what, name, t);
			}
		}
		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
				.info("Registered {} {}", registered, what);
	}

}
''' % (body_common, body_client)

io.open(OUT, 'w', encoding='utf-8', newline='\n').write(src)
print('generated: %d common, %d client' % (len(common), len(client)))
