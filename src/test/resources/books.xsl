<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <xsl:output method="html" indent="no"/>
    <xsl:param name="heading" select="'Книги'"/>
    <xsl:template match="/catalog">
        <section>
            <h1><xsl:value-of select="$heading"/></h1>
            <xsl:for-each select="book">
                <p id="{@id}"><xsl:value-of select="title"/></p>
            </xsl:for-each>
        </section>
    </xsl:template>
</xsl:stylesheet>
