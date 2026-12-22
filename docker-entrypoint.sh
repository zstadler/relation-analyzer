#!/bin/sh

if [ -n "${OVERPASS_URL}" ] ; then
    CATALINA_OPTS="${CATALINA_OPTS} -DoverpassUrl=${OVERPASS_URL}"
fi

if [ -n "${RA_MAX_HEAP}" ] ; then
    CATALINA_OPTS="${CATALINA_OPTS} -Xmx${RA_MAX_HEAP}"
fi

export CATALINA_OPTS
exec catalina.sh run
